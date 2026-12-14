package eu.europa.ec.simpl.offboarding.domain;

import java.time.Instant;
import java.util.UUID;

/** A forced off-boarding request with four eyes (AD-20). */
public record ForcedRequest(
        UUID id,
        UUID participantId,
        RequestState state,
        String reason,
        UUID basedOnOffboardingId,
        String requestedBy,
        Instant requestedAt,
        Instant expiresAt,
        String confirmedBy,
        UUID offboardingId,
        String cancelledBy) {

    /** A PENDING request whose expiresAt has passed is EXPIRED on read (D146). */
    public RequestState effectiveState(Instant now) {
        if (state == RequestState.PENDING && !now.isBefore(expiresAt)) {
            return RequestState.EXPIRED;
        }
        return state;
    }

    public ForcedRequest withEffectiveState(Instant now) {
        RequestState effective = effectiveState(now);
        if (effective == state) {
            return this;
        }
        return new ForcedRequest(
                id,
                participantId,
                effective,
                reason,
                basedOnOffboardingId,
                requestedBy,
                requestedAt,
                expiresAt,
                confirmedBy,
                offboardingId,
                cancelledBy);
    }
}
