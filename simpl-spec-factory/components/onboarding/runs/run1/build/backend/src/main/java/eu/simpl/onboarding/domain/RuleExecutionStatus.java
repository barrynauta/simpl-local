package eu.simpl.onboarding.domain;

/** Status of one rule execution (decision D8). FAULT is technical and retryable, REJECTED is the business outcome. */
public enum RuleExecutionStatus {
    NOT_EXECUTED,
    IN_PROGRESS,
    SUCCESS,
    REJECTED,
    FAULT;

    public boolean isEnded() {
        return this == SUCCESS || this == REJECTED || this == FAULT;
    }
}
