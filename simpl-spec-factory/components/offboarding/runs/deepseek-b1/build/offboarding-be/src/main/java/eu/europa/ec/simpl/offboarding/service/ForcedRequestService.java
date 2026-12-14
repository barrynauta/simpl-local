package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.domain.WorkingDayExpiry;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestListResponse;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestResponse;
import eu.europa.ec.simpl.offboarding.dto.OffboardingResponse;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.exception.ProblemException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import eu.europa.ec.simpl.offboarding.store.AttemptEndRow;
import eu.europa.ec.simpl.offboarding.store.AttemptStartRow;
import eu.europa.ec.simpl.offboarding.store.ForcedRequestRow;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

/**
 * The forced off-boarding request operations with four eyes (AD-20, OB-R16): create, list, cancel
 * and confirm. The confirmation reuses {@link OffboardingService#runForced} to run the attempt.
 */
@Service
public class ForcedRequestService {

    private final OffboardingStore store;
    private final OffboardingService offboarding;
    private final IdentityProviderClient idp;
    private final DomainClock clock;
    private final OffboardingProperties props;
    private final RequestContext ctx;

    public ForcedRequestService(
            OffboardingStore store,
            OffboardingService offboarding,
            IdentityProviderClient idp,
            DomainClock clock,
            OffboardingProperties props,
            RequestContext ctx) {
        this.store = store;
        this.offboarding = offboarding;
        this.idp = idp;
        this.clock = clock;
        this.props = props;
        this.ctx = ctx;
    }

    public ForcedOffboardingRequestResponse create(UUID participantId, String reason) {
        Instant now = clock.now();
        ParticipantRecord participant = readParticipant(participantId);
        if (participant.status() != ParticipantStatus.ACTIVE) {
            throw new ProblemException(
                    ProblemType.INVALID_STATE, "Only an active participant can be forced offboarded");
        }
        if (Boolean.TRUE.equals(participant.isAuthority())) {
            throw new ProblemException(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
        }

        Optional<AttemptEndRow> latest = store.findLatestEnd(participantId);
        if (latest.isEmpty() || latest.get().result() != OffboardingResult.STOPPED) {
            throw new ProblemException(
                    ProblemType.INVALID_STATE,
                    "Only an attempt stopped by checks that could not be performed can be forced");
        }
        AttemptEndRow stopped = latest.get();
        Optional<AttemptStartRow> start = store.findStart(stopped.attemptId());
        List<CheckResult> stoppedChecks = start.map(AttemptStartRow::checks).orElse(List.of());
        boolean hasNotPossible = stoppedChecks.stream().anyMatch(c -> c.outcome() == CheckOutcome.NOT_POSSIBLE);
        boolean hasFailed = stoppedChecks.stream().anyMatch(c -> c.outcome() == CheckOutcome.FAILED);
        if (!hasNotPossible || hasFailed) {
            throw new ProblemException(
                    ProblemType.INVALID_STATE,
                    "Only an attempt stopped by checks that could not be performed can be forced");
        }

        if (store.findPendingForcedRequest(participantId).isPresent()) {
            throw new ProblemException(
                    ProblemType.RESOURCE_IN_USE,
                    "A forced off-boarding request for this participant is already pending");
        }
        if (store.isLockHeld(participantId, now)) {
            throw new ProblemException(
                    ProblemType.RESOURCE_IN_USE,
                    "A forced off-boarding request for this participant is already pending");
        }

        UUID id = UUID.randomUUID();
        Instant expiresAt = props.getForcedRequestExpiry() == null
                ? WorkingDayExpiry.expiresAt(now, props.getTimeZone(), props.getForcedRequestExpiryWorkingDays())
                : now.plus(props.getForcedRequestExpiry());
        ForcedRequestRow row = new ForcedRequestRow(
                id,
                participantId,
                ForcedRequestState.PENDING,
                reason,
                stopped.attemptId(),
                ctx.operatorId(),
                now,
                expiresAt,
                null,
                null,
                null);
        try {
            store.insertForcedRequest(row);
        } catch (DataAccessException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
        return toResponse(row, now);
    }

    public ForcedOffboardingRequestListResponse list(UUID participantId, Set<ForcedRequestState> states) {
        readParticipant(participantId);
        Instant now = clock.now();
        List<ForcedOffboardingRequestResponse> items;
        try {
            items = store.findForcedRequestsByParticipant(participantId).stream()
                    .map(r -> toResponse(r, now))
                    .filter(r -> states == null || states.isEmpty() || states.contains(r.state()))
                    .toList();
        } catch (DataAccessException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
        return new ForcedOffboardingRequestListResponse(items);
    }

    public ForcedOffboardingRequestResponse cancel(UUID participantId, UUID requestId) {
        readParticipant(participantId);
        ForcedRequestRow row = findRequest(participantId, requestId);
        Instant now = clock.now();
        ForcedRequestState state = effectiveState(row, now);
        if (state != ForcedRequestState.PENDING) {
            throw new ProblemException(ProblemType.INVALID_STATE, "The request is not pending");
        }
        try {
            store.markForcedRequestCancelled(requestId, ctx.operatorId());
        } catch (DataAccessException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
        return toResponse(
                new ForcedRequestRow(
                        row.id(),
                        row.participantId(),
                        ForcedRequestState.CANCELLED,
                        row.reason(),
                        row.basedOnOffboardingId(),
                        row.requestedBy(),
                        row.requestedAt(),
                        row.expiresAt(),
                        null,
                        null,
                        ctx.operatorId()),
                now);
    }

    public OffboardingResponse confirm(UUID participantId, UUID requestId) {
        Instant now = clock.now();
        ParticipantRecord participant = readParticipant(participantId);
        ForcedRequestRow row = findRequest(participantId, requestId);
        // State first, also to the requester (A30).
        if (effectiveState(row, now) != ForcedRequestState.PENDING) {
            throw new ProblemException(ProblemType.INVALID_STATE, "The request is not pending");
        }
        String operatorId = ctx.operatorId();
        if (row.requestedBy().equals(operatorId)) {
            throw new ProblemException(ProblemType.SAME_OPERATOR, "A second operator must confirm this request");
        }
        if (participant.status() != ParticipantStatus.ACTIVE) {
            throw new ProblemException(
                    ProblemType.INVALID_STATE, "Only an active participant can be forced offboarded");
        }
        if (Boolean.TRUE.equals(participant.isAuthority())) {
            throw new ProblemException(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
        }

        ForcedRequestSummary summary = new ForcedRequestSummary(row.id(), row.requestedBy(), operatorId, row.reason());
        OffboardingResponse response = offboarding.runForced(participant, row.reason(), summary);

        try {
            store.markForcedRequestConfirmed(row.id(), operatorId, response.id());
        } catch (DataAccessException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
        return response;
    }

    private ForcedRequestRow findRequest(UUID participantId, UUID requestId) {
        ForcedRequestRow row;
        try {
            row = store.findForcedRequest(requestId)
                    .orElseThrow(() ->
                            new ProblemException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist"));
        } catch (DataAccessException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
        if (!row.participantId().equals(participantId)) {
            throw new ProblemException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist");
        }
        return row;
    }

    private ParticipantRecord readParticipant(UUID participantId) {
        Optional<ParticipantRecord> maybe;
        try {
            maybe = idp.getParticipant(participantId);
        } catch (NeighbourCallException e) {
            throw new ProblemException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", e);
        }
        return maybe.orElseThrow(
                () -> new ProblemException(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist"));
    }

    private ForcedRequestState effectiveState(ForcedRequestRow row, Instant now) {
        if (row.state() == ForcedRequestState.PENDING && row.expiresAt() != null && !now.isBefore(row.expiresAt())) {
            return ForcedRequestState.EXPIRED;
        }
        return row.state();
    }

    private ForcedOffboardingRequestResponse toResponse(ForcedRequestRow row, Instant now) {
        return new ForcedOffboardingRequestResponse(
                row.id(),
                row.participantId(),
                effectiveState(row, now),
                row.reason(),
                row.basedOnOffboardingId(),
                row.requestedBy(),
                row.requestedAt(),
                row.expiresAt(),
                row.confirmedBy(),
                row.offboardingId(),
                row.cancelledBy());
    }
}
