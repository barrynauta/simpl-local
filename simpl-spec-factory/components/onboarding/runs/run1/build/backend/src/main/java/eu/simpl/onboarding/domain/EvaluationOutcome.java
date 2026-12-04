package eu.simpl.onboarding.domain;

import java.util.Collection;

/**
 * The outcome of an evaluation once every execution has ended (decision D8, first match wins).
 */
public enum EvaluationOutcome {
    /** A required rule was REJECTED: back to IN_PROGRESS ('returned for correction'). */
    RETURN_FOR_CORRECTION,
    /** Anything else that cannot approve automatically: IN_REVIEW. */
    REVIEW,
    /** Every execution SUCCESS, at least one forApproval rule and at least one identity attribute: APPROVED. */
    AUTO_APPROVE;

    /** The view of one execution that the decision needs. */
    public record ExecutionResult(RuleExecutionStatus status, boolean required, boolean forApproval) {}

    /**
     * Decides the outcome.
     *
     * @param executions every execution of the request, all ended
     * @param hasIdentityAttributes whether the request has at least one identity attribute
     * @return the outcome
     */
    public static EvaluationOutcome decide(Collection<ExecutionResult> executions, boolean hasIdentityAttributes) {
        boolean requiredRejected =
                executions.stream().anyMatch(e -> e.required() && e.status() == RuleExecutionStatus.REJECTED);
        if (requiredRejected) {
            return RETURN_FOR_CORRECTION;
        }
        boolean anyFault = executions.stream().anyMatch(e -> e.status() == RuleExecutionStatus.FAULT);
        if (anyFault) {
            return REVIEW;
        }
        boolean allSuccess = executions.stream().allMatch(e -> e.status() == RuleExecutionStatus.SUCCESS);
        boolean anyForApproval = executions.stream().anyMatch(ExecutionResult::forApproval);
        if (allSuccess && anyForApproval && hasIdentityAttributes) {
            return AUTO_APPROVE;
        }
        return REVIEW;
    }
}
