package eu.simpl.offboarding.service;

import eu.simpl.offboarding.clients.Deadline;
import eu.simpl.offboarding.config.DomainClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.CheckRules;
import eu.simpl.offboarding.domain.ForcedRequestExpiry;
import eu.simpl.offboarding.domain.Participant;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.RequestState;
import eu.simpl.offboarding.domain.Types.Result;
import eu.simpl.offboarding.store.AttemptRecord;
import eu.simpl.offboarding.store.AttemptStore;
import eu.simpl.offboarding.store.ForcedRequestStore;
import eu.simpl.offboarding.store.ForcedRequestStore.Request;
import eu.simpl.offboarding.store.SupportStores;
import eu.simpl.offboarding.web.ApiException;
import eu.simpl.offboarding.web.ProblemType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/** Forced off-boarding with four eyes (AD-20, OFFB-25, OFFB-26; F1 to F4, A29, A30, A36, D132). */
@Service
public class ForcedRequestService {

    private static final int LIST_LIMIT = 100;

    private final OffboardingService offboarding;
    private final ChecksRunner checks;
    private final Recorder recorder;
    private final AttemptStore attempts;
    private final SupportStores support;
    private final ForcedRequestStore requests;
    private final DomainClock clock;
    private final OffboardingProperties props;

    public ForcedRequestService(OffboardingService offboarding, ChecksRunner checks, Recorder recorder, AttemptStore attempts,
                                SupportStores support, ForcedRequestStore requests, DomainClock clock, OffboardingProperties props) {
        this.offboarding = offboarding;
        this.checks = checks;
        this.recorder = recorder;
        this.attempts = attempts;
        this.support = support;
        this.requests = requests;
        this.clock = clock;
        this.props = props;
    }

    private Instant now() {
        return clock.now().truncatedTo(ChronoUnit.MILLIS);
    }

    private Participant read(UUID participantId) {
        return offboarding.readParticipant(participantId, Deadline.in(props.callDeadline()));
    }

    public Request create(UUID participantId, String reason, Plan.Operator operator) {
        Participant participant = read(participantId);
        Instant now = now();
        if (support.lockHeld(participantId)) {
            throw ApiException.inUse("An off-boarding of this participant is running");
        }
        requests.expireDue(participantId, now);
        if (requests.hasPending(participantId, now)) {
            throw ApiException.inUse("A forced off-boarding request for this participant is already pending");
        }
        if (participant.status() != ParticipantStatus.ACTIVE) {
            throw ApiException.invalidState("The participant is not active");
        }
        if (participant.isAuthority()) {
            throw ApiException.invalidState("The governance authority cannot be offboarded");
        }
        Optional<AttemptRecord> latest = attempts.latestEnded(participantId);
        if (latest.isEmpty() || latest.get().result() != Result.STOPPED || !CheckRules.forceable(latest.get().checks())) {
            throw ApiException.invalidState("Only an attempt stopped by checks that could not be performed can be forced");
        }
        Request request = new Request(UUID.randomUUID(), participantId, RequestState.PENDING, reason, latest.get().id(),
                operator.userId(), now, ForcedRequestExpiry.expiresAt(now, props.zone(), props.forcedRequestExpiryWorkingDays(),
                props.forcedRequestExpiry()).truncatedTo(ChronoUnit.MILLIS), null, null, null);
        try {
            requests.insert(request);
        } catch (DuplicateKeyException e) {
            throw ApiException.inUse("A forced off-boarding request for this participant is already pending");
        }
        return request;
    }

    public List<Request> list(UUID participantId, List<String> states) {
        read(participantId);
        Instant now = now();
        return requests.list(participantId, LIST_LIMIT).stream()
                .filter(r -> states.isEmpty() || states.contains(r.effectiveState(now).name()))
                .toList();
    }

    public Request cancel(UUID participantId, UUID requestId, Plan.Operator operator) {
        read(participantId);
        Request request = requests.find(participantId, requestId)
                .orElseThrow(() -> ApiException.notFound("The forced off-boarding request does not exist"));
        if (!requests.cancel(request.id(), operator.userId(), now())) {
            throw ApiException.invalidState("The request is not pending");
        }
        return requests.find(participantId, requestId).orElseThrow();
    }

    public AttemptRecord confirm(UUID participantId, UUID requestId, Plan.Operator operator) {
        long started = System.nanoTime();
        Participant participant = read(participantId);
        Request request = requests.find(participantId, requestId)
                .orElseThrow(() -> ApiException.notFound("The forced off-boarding request does not exist"));
        UUID owner = UUID.randomUUID();
        if (!support.tryLock(participantId, owner, props.lockTtl())) {
            throw ApiException.inUse("An off-boarding of this participant is already running");
        }
        try {
            if (request.effectiveState(now()) != RequestState.PENDING) {
                throw ApiException.invalidState("The request is not pending");
            }
            if (request.requestedBy().equals(operator.userId())) {
                throw new ApiException(ProblemType.SAME_OPERATOR, "A second operator must confirm this request");
            }
            if (participant.status() != ParticipantStatus.ACTIVE || participant.isAuthority()) {
                throw ApiException.invalidState("The off-boarding is not allowed for the participant in its current status");
            }
            AttemptRecord.ForcedSummary forced = new AttemptRecord.ForcedSummary(request.id(), request.requestedBy(), operator.userId(), request.reason());
            Plan plan = offboarding.plan(participant, operator, request.reason(), started, forced);
            List<CheckOutcome> outcomes = checks.run(plan);
            if (!CheckRules.noneFailed(outcomes)) {
                return recorder.stopped(plan, outcomes);
            }
            return offboarding.change(plan, outcomes);
        } finally {
            try {
                support.unlock(participantId, owner);
            } catch (DataAccessException e) {
                // the lock expires
            }
        }
    }

    public Instant clockNow() {
        return now();
    }
}
