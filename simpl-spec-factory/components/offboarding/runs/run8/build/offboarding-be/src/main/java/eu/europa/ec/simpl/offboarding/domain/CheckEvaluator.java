package eu.europa.ec.simpl.offboarding.domain;

import java.util.List;

/** Pure rules that turn agent and catalogue answers into check outcomes (OFFB-5, OFFB-6, OFFB-7, C3, A28, A40). */
public final class CheckEvaluator {

    private CheckEvaluator() {}

    /**
     * Contract check over the agents that were asked.
     *
     * @param answers the answers of the agents asked
     * @param someAgentNotAsked a recorded agent was not asked (latest credential not VALID, or beyond the limit)
     * @return the outcome of ACTIVE_CONTRACTS
     */
    public static CheckOutcome contracts(List<AgentAnswer> answers, boolean someAgentNotAsked) {
        int total = 0;
        boolean missing = someAgentNotAsked || answers.isEmpty();
        for (AgentAnswer answer : answers) {
            if (answer.possible()) {
                total += answer.active();
            } else {
                missing = true;
            }
        }
        // One agent not asked or without an answer makes the check NOT_POSSIBLE without a count, also when
        // another agent reported something active (C3, OFFB-7 AC3). Operator patch 12 Dec 2026: was A-CW1.
        if (missing) {
            return CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        return CheckOutcome.counted(CheckType.ACTIVE_CONTRACTS, total);
    }

    /**
     * Contract check for a participant without any recorded agent (A18, A40).
     *
     * @param credentialListsRead every credential list (VALID, SUSPENDED, REVOKED, EXPIRED) could be read
     * @param anyCredential at least one credential in any status was listed
     * @return NOT_APPLICABLE when it never held a credential, NOT_POSSIBLE otherwise
     */
    public static CheckOutcome contractsWithoutAgents(boolean credentialListsRead, boolean anyCredential) {
        Outcome outcome = credentialListsRead && !anyCredential ? Outcome.NOT_APPLICABLE : Outcome.NOT_POSSIBLE;
        return CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, outcome);
    }

    /**
     * Resource description check from the catalogue count.
     *
     * @param active the count, or null when the catalogue gave no valid answer
     * @return the outcome of ACTIVE_RESOURCE_DESCRIPTIONS
     */
    public static CheckOutcome resources(Integer active) {
        if (active == null) {
            return CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
        }
        return CheckOutcome.counted(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, active);
    }

    public static CheckOutcome resourcesNotApplicable() {
        return CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE);
    }

    /** True when every check lets an ordinary off-boarding go on. */
    public static boolean allPassed(List<CheckOutcome> checks) {
        return checks.stream().allMatch(c -> c.outcome().letsOffboardingGoOn());
    }

    /** True when any check found something active. A forced confirmation stops only on this (F2). */
    public static boolean anyFailed(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED);
    }

    /** An attempt can be forced when it ended STOPPED with a NOT_POSSIBLE check and no FAILED check (F2). */
    public static boolean forceable(OffboardingResult result, List<CheckOutcome> checks) {
        boolean notPossible = checks.stream().anyMatch(c -> c.outcome() == Outcome.NOT_POSSIBLE);
        return result == OffboardingResult.STOPPED && notPossible && !anyFailed(checks);
    }
}
