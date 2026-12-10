package eu.europa.ec.simpl.offboarding.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import java.time.Instant;
import java.util.UUID;

/** A forced off-boarding request (AD-20); the state shown is derived: a passed expiresAt shows EXPIRED (D146). */
@JsonInclude(JsonInclude.Include.NON_NULL)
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

    /** The state at the given time: PENDING past its expiry reads EXPIRED. */
    public ForcedRequest at(Instant now) {
        if (state == RequestState.PENDING && !now.isBefore(expiresAt)) {
            return new ForcedRequest(
                    id,
                    participantId,
                    RequestState.EXPIRED,
                    reason,
                    basedOnOffboardingId,
                    requestedBy,
                    requestedAt,
                    expiresAt,
                    confirmedBy,
                    offboardingId,
                    cancelledBy);
        }
        return this;
    }
}
