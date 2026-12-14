package eu.europa.ec.simpl.offboarding.domain;

/** The recorded outcome of one check; activeCount is present only when the outcome is FAILED. */
public record CheckResult(Check check, CheckOutcome outcome, Integer activeCount) {}
