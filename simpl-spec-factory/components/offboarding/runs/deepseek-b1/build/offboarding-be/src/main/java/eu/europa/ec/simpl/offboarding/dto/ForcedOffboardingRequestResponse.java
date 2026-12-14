package eu.europa.ec.simpl.offboarding.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import java.time.Instant;
import java.util.UUID;

/** A forced off-boarding request with four eyes (AD-20). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ForcedOffboardingRequestResponse(
        UUID id,
        UUID participantId,
        ForcedRequestState state,
        String reason,
        UUID basedOnOffboardingId,
        String requestedBy,
        Instant requestedAt,
        Instant expiresAt,
        String confirmedBy,
        UUID offboardingId,
        String cancelledBy) {}
