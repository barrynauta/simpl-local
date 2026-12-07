package eu.simpl.offboarding.service;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.ApiProblem;
import eu.simpl.offboarding.domain.CheckEvaluator;
import eu.simpl.offboarding.domain.ExpiryCalculator;
import eu.simpl.offboarding.domain.ProblemType;
import eu.simpl.offboarding.domain.Types.ForcedRequestState;
import eu.simpl.offboarding.domain.Types.Participant;
import eu.simpl.offboarding.domain.Types.Result;
import eu.simpl.offboarding.store.OffboardingStore;
import eu.simpl.offboarding.store.Records.ForcedRequest;
import eu.simpl.offboarding.store.Records.LatestAttempt;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/** Forced off-boarding requests with four eyes (AD-20, F1 to F4, D112, A30, A36). */
@Service
public class ForcedRequests {

    private final OffboardingService offboarding;
    private final OffboardingStore store;
    private final OffboardingProperties props;

    public ForcedRequests(OffboardingService offboarding, OffboardingStore store, OffboardingProperties props) {
        this.offboarding = offboarding;
        this.store = store;
        this.props = props;
    }

    public ForcedRequest create(UUID participantId, String reason, String requestedBy) {
        Participant p = offboarding.readParticipant(participantId);
        OffboardingService.ensureActiveNotAuthority(p);
        if (OffboardingService.guardStore(() -> store.isLocked(participantId))) {
            throw new ApiProblem(ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is running");
        }
        if (OffboardingService.guardStore(() -> store.hasPendingForced(participantId))) {
            throw new ApiProblem(ProblemType.RESOURCE_IN_USE,
                    "A forced off-boarding request for this participant is already pending");
        }
        Optional<LatestAttempt> latest = OffboardingService.guardStore(() -> store.latestAttempt(participantId));
        if (latest.isEmpty() || latest.get().result() != Result.STOPPED
                || !CheckEvaluator.forceable(latest.get().checks())) {
            throw new ApiProblem(ProblemType.INVALID_STATE,
                    "Only an attempt stopped by checks that could not be performed can be forced");
        }
        Instant now = OffboardingService.now();
        Instant expiresAt = ExpiryCalculator.expiresAt(now, props.zone(), props.forcedRequestExpiryWorkingDays(),
                props.forcedRequestExpiry());
        ForcedRequest request = new ForcedRequest(UUID.randomUUID(), participantId, ForcedRequestState.PENDING, reason,
                latest.get().id(), requestedBy, now, expiresAt, null, null, null);
        try {
            OffboardingService.guardStore(() -> {
                store.expireDue();
                store.insertForced(request);
                return null;
            });
        } catch (DuplicateKeyException e) {
            throw new ApiProblem(ProblemType.RESOURCE_IN_USE,
                    "A forced off-boarding request for this participant is already pending");
        }
        return request;
    }

    public List<ForcedRequest> list(UUID participantId, Collection<ForcedRequestState> states) {
        offboarding.readParticipant(participantId);
        return OffboardingService.guardStore(() -> store.listForced(participantId, states, 100));
    }

    public ForcedRequest cancel(UUID participantId, UUID requestId, String cancelledBy) {
        offboarding.readParticipant(participantId);
        ForcedRequest request = find(participantId, requestId);
        if (request.effectiveState(Instant.now()) != ForcedRequestState.PENDING
                || !OffboardingService.guardStore(() -> store.cancelForced(requestId, cancelledBy))) {
            throw new ApiProblem(ProblemType.INVALID_STATE, "The request is not pending");
        }
        return find(participantId, requestId);
    }

    /** The checks of a confirmation before anything runs: state first, then the operator (A30, F1). */
    ForcedRequest pendingForConfirmation(UUID participantId, UUID requestId, String confirmer) {
        ForcedRequest request = find(participantId, requestId);
        if (request.effectiveState(Instant.now()) != ForcedRequestState.PENDING) {
            throw new ApiProblem(ProblemType.INVALID_STATE, "The request is not pending");
        }
        if (request.requestedBy().equals(confirmer)) {
            throw new ApiProblem(ProblemType.SAME_OPERATOR, "A second operator must confirm this request");
        }
        return request;
    }

    public ForcedRequest find(UUID participantId, UUID requestId) {
        return OffboardingService.guardStore(() -> store.findForced(participantId, requestId))
                .orElseThrow(() -> new ApiProblem(ProblemType.RESOURCE_NOT_FOUND,
                        "The forced off-boarding request does not exist"));
    }
}
