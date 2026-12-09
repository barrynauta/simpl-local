package eu.simpl.onboarding.domain;

import java.util.List;

/** Pure evaluation logic of D8: composite strategies and the request outcome after evaluation. */
public final class RuleOutcomes {

    private RuleOutcomes() {}

    /** Combines child outcomes of a composite rule (D8). */
    public static ExecutionStatus combine(CompositeStrategy strategy, List<ExecutionStatus> children) {
        if (strategy == CompositeStrategy.AT_LEAST_ONE) {
            if (children.contains(ExecutionStatus.SUCCESS)) {
                return ExecutionStatus.SUCCESS;
            }
            return children.contains(ExecutionStatus.FAULT) ? ExecutionStatus.FAULT : ExecutionStatus.REJECTED;
        }
        if (children.contains(ExecutionStatus.FAULT)) {
            return ExecutionStatus.FAULT;
        }
        return children.contains(ExecutionStatus.REJECTED) ? ExecutionStatus.REJECTED : ExecutionStatus.SUCCESS;
    }

    /** One finished execution of a top-level rule, as input for the request outcome. */
    public record Finished(ExecutionStatus status, boolean required, boolean forApproval) {}

    /**
     * Outcome of a request when all executions have ended, first match wins (D8): a required rule REJECTED
     * returns the request for correction; any FAULT sends it to review; all SUCCESS with an auto approval rule
     * and at least one identity attribute approves it; otherwise review.
     */
    public static RequestAction outcome(List<Finished> executions, boolean hasIdentityAttributes) {
        boolean requiredRejected =
                executions.stream().anyMatch(e -> e.required() && e.status() == ExecutionStatus.REJECTED);
        if (requiredRejected) {
            return RequestAction.RETURN_FOR_CORRECTION;
        }
        if (executions.stream().anyMatch(e -> e.status() == ExecutionStatus.FAULT)) {
            return RequestAction.EVALUATION_TO_REVIEW;
        }
        boolean allSuccess = executions.stream().allMatch(e -> e.status() == ExecutionStatus.SUCCESS);
        boolean autoApproval = executions.stream().anyMatch(Finished::forApproval);
        if (allSuccess && autoApproval && hasIdentityAttributes) {
            return RequestAction.AUTOMATIC_APPROVAL;
        }
        return RequestAction.EVALUATION_TO_REVIEW;
    }

    /** Whether an execution must run on submit (D8): every execution that is not SUCCESS. */
    public static boolean mustRunOnSubmit(ExecutionStatus status) {
        return status != ExecutionStatus.SUCCESS;
    }
}
