package eu.simpl.offboarding.service;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.ApiException;
import eu.simpl.offboarding.domain.Domain.CheckOutcome;
import eu.simpl.offboarding.domain.Domain.ForcedOffboardingRequest;
import eu.simpl.offboarding.domain.Domain.Offboarding;
import eu.simpl.offboarding.domain.Domain.Outcome;
import eu.simpl.offboarding.domain.Domain.Participant;
import eu.simpl.offboarding.domain.Domain.ParticipantStatus;
import eu.simpl.offboarding.domain.Domain.RequestState;
import eu.simpl.offboarding.domain.Domain.Result;
import eu.simpl.offboarding.domain.WorkingDays;
import eu.simpl.offboarding.store.Store;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/** Create, list and cancel forced off-boarding requests (AD-20, D112). Confirmation runs in OffboardingService. */
@Service
public class ForcedRequestService {
    private final OffboardingService offboarding;
    private final Store store;
    private final OffboardingProperties p;

    public ForcedRequestService(OffboardingService offboarding, Store store, OffboardingProperties p) {
        this.offboarding = offboarding;
        this.store = store;
        this.p = p;
    }

    public ForcedOffboardingRequest create(UUID participantId, String reason, String userId) {
        Participant participant = offboarding.readForAttempt(participantId, Instant.now());
        if (participant.status() != ParticipantStatus.ACTIVE) {
            throw ApiException.invalidState("The participant is not ACTIVE.");
        }
        store.expireRequests(participantId);
        if (store.lockHeld(participantId) || store.hasPending(participantId)) {
            throw ApiException.inUse("An off-boarding attempt is running or a forced request is pending.");
        }
        Optional<Offboarding> latest = store.latestEnded(participantId);
        if (latest.isEmpty() || !forceable(latest.get())) {
            throw ApiException.invalidState(
                    "The latest attempt did not stop only because a check could not be performed.");
        }
        Instant requestedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        ForcedOffboardingRequest r = new ForcedOffboardingRequest(UUID.randomUUID(), participantId,
                RequestState.PENDING, reason, latest.get().id(), userId, requestedAt,
                WorkingDays.expiresAt(requestedAt, p.forcedRequestExpiryWorkingDays(), p.timeZone(),
                        p.forcedRequestExpiry()), null, null, null);
        try {
            store.insertRequest(r);
        } catch (DuplicateKeyException e) {
            throw ApiException.inUse("A forced request is already pending.");
        }
        return r;
    }

    /** STOPPED with at least one NOT_POSSIBLE and no FAILED check (F2). */
    static boolean forceable(Offboarding latest) {
        List<CheckOutcome> checks = latest.checks() == null ? List.of() : latest.checks();
        return latest.result() == Result.STOPPED
                && checks.stream().anyMatch(c -> c.outcome() == Outcome.NOT_POSSIBLE)
                && checks.stream().noneMatch(c -> c.outcome() == Outcome.FAILED);
    }

    public List<ForcedOffboardingRequest> list(UUID participantId, List<RequestState> states) {
        store.expireRequests(participantId);
        return store.listRequests(participantId).stream()
                .filter(r -> states == null || states.isEmpty() || states.contains(r.state())).toList();
    }

    public ForcedOffboardingRequest cancel(UUID participantId, UUID requestId, String userId) {
        store.expireRequests(participantId);
        ForcedOffboardingRequest r = store.findRequest(participantId, requestId)
                .orElseThrow(() -> ApiException.notFound("No forced off-boarding request with this id."));
        if (r.state() != RequestState.PENDING
                || !store.updateRequestState(requestId, RequestState.CANCELLED, null, null, userId)) {
            throw ApiException.invalidState("The forced off-boarding request is not pending.");
        }
        return store.findRequest(participantId, requestId).orElseThrow();
    }
}
