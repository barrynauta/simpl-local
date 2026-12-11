package eu.europa.ec.simpl.offboarding.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.offboarding.client.CallContext;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.Model.Participant;
import eu.europa.ec.simpl.offboarding.domain.Model.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Model.RequestState;
import eu.europa.ec.simpl.offboarding.domain.WorkingDays;
import eu.europa.ec.simpl.offboarding.store.Store;
import eu.europa.ec.simpl.offboarding.web.ApiException;
import eu.europa.ec.simpl.offboarding.web.ProblemType;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;

/** Forced off-boarding with four eyes (AD-20, OB-R16, OFFB-25, OFFB-26). */
public class ForcedRequestService {
    private final OffboardingService offboarding;
    private final Store store;
    private final DomainClock clock;
    private final OffboardingProperties props;

    public ForcedRequestService(
            OffboardingService offboarding, Store store, DomainClock clock, OffboardingProperties props) {
        this.offboarding = offboarding;
        this.store = store;
        this.clock = clock;
        this.props = props;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RequestView(
            String id,
            String participantId,
            String state,
            String reason,
            String basedOnOffboardingId,
            String requestedBy,
            String requestedAt,
            String expiresAt,
            String confirmedBy,
            String offboardingId,
            String cancelledBy) {}

    public record RequestList(List<RequestView> items) {}

    /** A PENDING request past its expiry shows EXPIRED at once (D146). */
    RequestState effective(Store.ForcedRow r, Instant now) {
        return r.state() == RequestState.PENDING && !now.isBefore(r.expiresAt()) ? RequestState.EXPIRED : r.state();
    }

    RequestView view(Store.ForcedRow r, Instant now) {
        RequestState state = effective(r, now);
        return new RequestView(
                r.id().toString(),
                r.participantId(),
                state.name(),
                r.reason(),
                r.basedOnOffboardingId().toString(),
                r.requestedBy(),
                OffboardingView.time(r.requestedAt()),
                OffboardingView.time(r.expiresAt()),
                state == RequestState.CONFIRMED ? r.confirmedBy() : null,
                state == RequestState.CONFIRMED && r.offboardingId() != null
                        ? r.offboardingId().toString()
                        : null,
                state == RequestState.CANCELLED ? r.cancelledBy() : null);
    }

    public RequestView create(String participantId, String reason, String operatorId, CallContext ctx) {
        Participant p = offboarding.readParticipant(participantId, ctx);
        Instant now = clock.now();
        if (store.locked(participantId) || store.hasPending(participantId, now)) {
            throw new ApiException(
                    ProblemType.RESOURCE_IN_USE,
                    "A forced off-boarding request for this participant is already pending");
        }
        if (p.status() != ParticipantStatus.ACTIVE) {
            throw new ApiException(ProblemType.INVALID_STATE, "The participant is not active");
        }
        if (p.isAuthority()) {
            throw new ApiException(ProblemType.INVALID_STATE, "The governance authority cannot be offboarded");
        }
        Store.Attempt latest = store.latestAttempt(participantId)
                .orElseThrow(() -> new ApiException(
                        ProblemType.INVALID_STATE,
                        "Only an attempt stopped by checks that could not be performed can be forced"));
        if (!"STOPPED".equals(latest.end().result())
                || !CheckEvaluator.forceable(latest.start().checks())) {
            throw new ApiException(
                    ProblemType.INVALID_STATE,
                    "Only an attempt stopped by checks that could not be performed can be forced");
        }
        store.expire(now, participantId);
        Instant expires = WorkingDays.expiresAt(
                now, ZoneId.of(props.timeZone()), props.forcedRequestExpiryWorkingDays(), props.forcedRequestExpiry());
        Store.ForcedRow row = new Store.ForcedRow(
                UUID.randomUUID(),
                participantId,
                RequestState.PENDING,
                reason,
                latest.start().id(),
                operatorId,
                now,
                expires,
                null,
                null,
                null);
        try {
            store.insertForced(row);
        } catch (DuplicateKeyException e) {
            throw new ApiException(
                    ProblemType.RESOURCE_IN_USE,
                    "A forced off-boarding request for this participant is already pending");
        }
        return view(row, now);
    }

    public RequestList list(String participantId, Set<RequestState> states, CallContext ctx) {
        offboarding.readParticipant(participantId, ctx);
        Instant now = clock.now();
        return new RequestList(store.forcedOf(participantId).stream()
                .map(r -> view(r, now))
                .filter(v -> states.isEmpty() || states.contains(RequestState.valueOf(v.state())))
                .toList());
    }

    public RequestView cancel(String participantId, UUID requestId, String operatorId, CallContext ctx) {
        offboarding.readParticipant(participantId, ctx);
        Instant now = clock.now();
        Store.ForcedRow r = store.forced(participantId, requestId)
                .orElseThrow(() -> new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The request does not exist"));
        if (effective(r, now) != RequestState.PENDING || !store.cancel(requestId, operatorId, now)) {
            throw new ApiException(ProblemType.INVALID_STATE, "The request is not pending");
        }
        return view(store.forced(participantId, requestId).orElseThrow(), clock.now());
    }

    public OffboardingView confirm(String participantId, UUID requestId, String operatorId, CallContext ctx) {
        Participant p = offboarding.readParticipant(participantId, ctx);
        Instant now = clock.now();
        Store.ForcedRow r = store.forced(participantId, requestId)
                .orElseThrow(() -> new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The request does not exist"));
        if (effective(r, now) != RequestState.PENDING) {
            throw new ApiException(ProblemType.INVALID_STATE, "The request is not pending");
        }
        if (r.requestedBy().equals(operatorId)) {
            throw new ApiException(ProblemType.SAME_OPERATOR, "A second operator must confirm this request");
        }
        UUID owner = UUID.randomUUID();
        if (!store.lock(participantId, owner, props.lockTtl())) {
            throw new ApiException(
                    ProblemType.RESOURCE_IN_USE, "An off-boarding of this participant is already running");
        }
        try {
            if (p.status() != ParticipantStatus.ACTIVE || p.isAuthority()) {
                throw new ApiException(ProblemType.INVALID_STATE, "The participant is not active");
            }
            return offboarding.runForced(
                    p, new OffboardingService.Forced(r.id(), r.requestedBy(), r.reason()), operatorId, ctx);
        } catch (IllegalStateException e) {
            throw new ApiException(ProblemType.INVALID_STATE, "The request is not pending");
        } finally {
            offboarding.unlock(participantId, owner);
        }
    }
}
