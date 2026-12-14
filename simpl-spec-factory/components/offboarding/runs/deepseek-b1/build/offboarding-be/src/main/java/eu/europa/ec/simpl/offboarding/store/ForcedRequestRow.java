package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import java.time.Instant;
import java.util.UUID;

/** A forced off-boarding request row (AD-20). */
public record ForcedRequestRow(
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
