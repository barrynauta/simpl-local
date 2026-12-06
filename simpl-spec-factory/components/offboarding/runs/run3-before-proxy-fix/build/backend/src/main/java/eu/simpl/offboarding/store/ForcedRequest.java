package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.Model.RequestState;

import java.time.Instant;

/** A forced off-boarding request (ForcedOffboardingRequest schema). */
public record ForcedRequest(String id, String participantId, RequestState state, String reason, String basedOn,
                            String requestedBy, Instant requestedAt, Instant expiresAt, String confirmedBy,
                            String offboardingId, String cancelledBy) {
}
