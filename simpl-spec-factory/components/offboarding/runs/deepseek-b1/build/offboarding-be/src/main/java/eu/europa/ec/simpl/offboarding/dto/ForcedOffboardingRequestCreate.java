package eu.europa.ec.simpl.offboarding.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A request for a forced off-boarding (AD-20). The reason is mandatory. */
public record ForcedOffboardingRequestCreate(@NotBlank @Size(min = 20, max = 2000) String reason) {}
