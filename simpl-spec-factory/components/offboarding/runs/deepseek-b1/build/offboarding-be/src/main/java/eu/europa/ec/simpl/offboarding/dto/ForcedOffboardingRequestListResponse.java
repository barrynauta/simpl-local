package eu.europa.ec.simpl.offboarding.dto;

import java.util.List;

/** The list of forced off-boarding requests of a participant. */
public record ForcedOffboardingRequestListResponse(List<ForcedOffboardingRequestResponse> items) {}
