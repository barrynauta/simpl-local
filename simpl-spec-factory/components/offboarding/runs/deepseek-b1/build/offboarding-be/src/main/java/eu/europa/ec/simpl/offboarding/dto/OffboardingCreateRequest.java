package eu.europa.ec.simpl.offboarding.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The operator's request to off-board a participant (m28, V1). The reason is mandatory. */
public record OffboardingCreateRequest(@NotBlank @Size(min = 20, max = 2000) String reason) {}
