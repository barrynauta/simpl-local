package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.config.DomainClock;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.ApiProblem;
import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestExpiry;
import eu.europa.ec.simpl.offboarding.domain.Participant;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.RequestState;
import eu.europa.ec.simpl.offboarding.store.AttemptStore;
import eu.europa.ec.simpl.offboarding.store.ForcedRequestStore;
import eu.europa.ec.simpl.offboarding.store.LockStore;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

/** Create, list and cancel forced off-boarding requests (AD-20, F1 to F3, D131, D132, D146). */
@Log4j2
@Service
public class ForcedRequestService {

    public static final int LIST_LIMIT = 100;

    private final ParticipantReader reader;
    private final ForcedRequestStore requests;
    private final AttemptStore attempts;
    private final LockStore locks;
    private final ForcedRequestExpiry expiry;
    private final DomainClock domainClock;
    private final Clock systemClock;
    private final OffboardingProperties properties;

    public ForcedRequestService(
            ParticipantReader reader,
            ForcedRequestStore requests,
            AttemptStore attempts,
            LockStore locks,
            ForcedRequestExpiry expiry,
            DomainClock domainClock,
            Clock systemClock,
            OffboardingProperties properties) {
        this.reader = reader;
        this.requests = requests;
        this.attempts = attempts;
        this.locks = locks;
        this.expiry = expiry;
        this.domainClock = domainClock;
        this.systemClock = systemClock;
        this.properties = properties;
    }

    private Deadline deadline() {
        return Deadline.in(systemClock, properties.callDeadline());
    }

    /** P first, then resourceInUse (attempt running or request pending), then the state checks (D132). */
    public ForcedRequest create(UUID participantId, String reason, Operator operator) {
        Participant participant = reader.read(participantId, deadline());
        Instant now = domainClock.instant();
        if (locks.isHeld(participantId)) {
            throw ApiProblem.inUse("An off-boarding attempt for this participant is running.");
        }
        if (requests.pendingExists(participantId, now)) {
            throw ApiProblem.inUse("A forced off-boarding request for this participant is pending.");
        }
        if (participant.authority()) {
            throw ApiProblem.invalidState("The governance authority cannot be off-boarded.");
        }
        if (participant.status() != ParticipantStatus.ACTIVE) {
            throw ApiProblem.invalidState("The participant is " + participant.status() + ", not ACTIVE.");
        }
        AttemptRecord latest = attempts.latest(participantId)
                .filter(a -> CheckEvaluator.forceable(a.result(), a.checks()))
                .orElseThrow(() -> ApiProblem.invalidState(
                        "The latest attempt did not stop only because a check could not be performed."));
        requests.expireFor(participantId, now);
        ForcedRequest request = new ForcedRequest(
                UUID.randomUUID(),
                participantId,
                RequestState.PENDING,
                reason,
                latest.id(),
                operator.id(),
                now,
                expiry.expiresAt(now),
                null,
                null,
                null);
        if (!requests.insertPending(request)) {
            throw ApiProblem.inUse("A forced off-boarding request for this participant is pending.");
        }
        log.info("Forced off-boarding request {} for {} recorded by {}", request.id(), participantId, operator.id());
        return request;
    }

    /** Newest first; past expiry listed as EXPIRED (D146); optional state filter. */
    public List<ForcedRequest> list(UUID participantId, Set<RequestState> states) {
        reader.read(participantId, deadline());
        Instant now = domainClock.instant();
        return requests.list(participantId, LIST_LIMIT).stream()
                .map(r -> r.withEffectiveState(now))
                .filter(r -> states == null || states.isEmpty() || states.contains(r.state()))
                .toList();
    }

    public ForcedRequest cancel(UUID participantId, UUID requestId, Operator operator) {
        reader.read(participantId, deadline());
        Instant now = domainClock.instant();
        ForcedRequest request = requests.find(participantId, requestId)
                .orElseThrow(() -> ApiProblem.notFound("The forced off-boarding request does not exist."))
                .withEffectiveState(now);
        if (request.state() != RequestState.PENDING || !requests.cancel(participantId, requestId, operator.id(), now)) {
            throw ApiProblem.invalidState("The forced off-boarding request is " + request.state() + ".");
        }
        return requests.find(participantId, requestId).orElseThrow().withEffectiveState(now);
    }
}
