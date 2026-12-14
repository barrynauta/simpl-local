package eu.europa.ec.simpl.offboarding.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;

/** The outcome of one check. activeCount is present only when the outcome is FAILED. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckOutcomeResponse(Check check, CheckOutcome outcome, Integer activeCount) {}
