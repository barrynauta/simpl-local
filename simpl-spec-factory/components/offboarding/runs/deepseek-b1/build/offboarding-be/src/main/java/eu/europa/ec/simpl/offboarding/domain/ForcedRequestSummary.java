package eu.europa.ec.simpl.offboarding.domain;

import java.util.UUID;

/** The forced request of a FORCED attempt, as recorded with the attempt. */
public record ForcedRequestSummary(UUID id, String requestedBy, String confirmedBy, String reason) {}
