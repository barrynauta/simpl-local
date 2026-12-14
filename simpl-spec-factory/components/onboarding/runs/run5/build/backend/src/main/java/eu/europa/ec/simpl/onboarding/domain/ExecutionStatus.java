package eu.europa.ec.simpl.onboarding.domain;

/** Value set ExecutionStatus, as in the published OpenAPI and the glossary. */
public enum ExecutionStatus {
    NOT_EXECUTED,
    IN_PROGRESS,
    SUCCESS,
    REJECTED,
    FAULT
}
