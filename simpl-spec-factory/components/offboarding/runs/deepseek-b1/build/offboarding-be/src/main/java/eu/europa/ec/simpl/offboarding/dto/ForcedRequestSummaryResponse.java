package eu.europa.ec.simpl.offboarding.dto;

import java.util.UUID;

/** The forced request of a FORCED attempt, as recorded with the attempt. */
public record ForcedRequestSummaryResponse(UUID id, String requestedBy, String confirmedBy, String reason) {}
