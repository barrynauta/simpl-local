package eu.simpl.onboarding.domain;

import java.util.Collection;

/** How a composite rule combines its children (decision D8). */
public enum CompositeStrategy {
    ALL,
    AT_LEAST_ONE;

    /**
     * Combines ended child outcomes. ALL: any FAULT gives FAULT, else any REJECTED gives REJECTED, else SUCCESS.
     * AT_LEAST_ONE: any SUCCESS gives SUCCESS, else any FAULT gives FAULT, else REJECTED.
     *
     * @param children the outcomes of the children, each SUCCESS, REJECTED or FAULT
     * @return the combined outcome
     */
    public RuleExecutionStatus combine(Collection<RuleExecutionStatus> children) {
        if (this == ALL) {
            if (children.contains(RuleExecutionStatus.FAULT)) {
                return RuleExecutionStatus.FAULT;
            }
            return children.contains(RuleExecutionStatus.REJECTED)
                    ? RuleExecutionStatus.REJECTED
                    : RuleExecutionStatus.SUCCESS;
        }
        if (children.contains(RuleExecutionStatus.SUCCESS)) {
            return RuleExecutionStatus.SUCCESS;
        }
        return children.contains(RuleExecutionStatus.FAULT) ? RuleExecutionStatus.FAULT : RuleExecutionStatus.REJECTED;
    }
}
