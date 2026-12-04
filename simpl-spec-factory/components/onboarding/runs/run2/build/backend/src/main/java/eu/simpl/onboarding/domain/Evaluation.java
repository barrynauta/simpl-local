package eu.simpl.onboarding.domain;

import eu.simpl.onboarding.domain.Enums.ExecutionStatus;
import eu.simpl.onboarding.domain.Enums.Strategy;
import java.util.List;

/** Rule evaluation outcomes of D8. Pure functions. */
public final class Evaluation {

    /** What the end of an evaluation does with the request. */
    public enum Outcome { RETURN_FOR_CORRECTION, IN_REVIEW, AUTO_APPROVE }

    /** One ended execution as the outcome rule needs it. */
    public record Result(ExecutionStatus status, boolean required, boolean forApproval) {
    }

    private Evaluation() {
    }

    /**
     * D8 precedence, first match wins: (1) a required rule REJECTED: returned for correction; (2) any FAULT: in review;
     * (3) every execution SUCCESS, at least one forApproval rule and at least one identity attribute: automatic
     * approval; (4) otherwise in review.
     */
    public static Outcome outcome(List<Result> results, boolean hasIdentityAttributes) {
        if (results.stream().anyMatch(r -> r.required() && r.status() == ExecutionStatus.REJECTED)) {
            return Outcome.RETURN_FOR_CORRECTION;
        }
        if (results.stream().anyMatch(r -> r.status() == ExecutionStatus.FAULT)) {
            return Outcome.IN_REVIEW;
        }
        boolean allSuccess = !results.isEmpty()
                && results.stream().allMatch(r -> r.status() == ExecutionStatus.SUCCESS);
        boolean anyForApproval = results.stream().anyMatch(Result::forApproval);
        if (allSuccess && anyForApproval && hasIdentityAttributes) {
            return Outcome.AUTO_APPROVE;
        }
        return Outcome.IN_REVIEW;
    }

    /**
     * Composite results (D8). ALL: any child FAULT gives FAULT, else any REJECTED gives REJECTED, else SUCCESS.
     * AT_LEAST_ONE: any SUCCESS gives SUCCESS, else any FAULT gives FAULT, else REJECTED.
     */
    public static ExecutionStatus composite(Strategy strategy, List<ExecutionStatus> children) {
        if (strategy == Strategy.AT_LEAST_ONE) {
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

    /** An execution (re)runs on submit unless it is SUCCESS; uploads reset it to NOT_EXECUTED (D8, D10). */
    public static boolean mustRunOnSubmit(ExecutionStatus status) {
        return status != ExecutionStatus.SUCCESS;
    }
}
