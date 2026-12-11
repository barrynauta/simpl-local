package eu.europa.ec.simpl.offboarding.domain;

import eu.europa.ec.simpl.offboarding.domain.Model.Check;
import eu.europa.ec.simpl.offboarding.domain.Model.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Model.Outcome;
import java.util.List;

/** Pure rules of the checks (OFFB-5 to OFFB-8, C3, A28, A40, D152). */
public final class CheckEvaluator {
    private CheckEvaluator() {}

    /** One agent's answer: counts, or null when the agent could not be asked or did not answer validly. */
    public record AgentCounts(int agreements, int negotiations) {}

    /**
     * Combines the agent answers. incomplete is true when a recorded agent was not asked (latest credential not VALID,
     * beyond the agent limit). Any missing answer, or an incomplete set, gives NOT_POSSIBLE without a count (C3).
     */
    public static CheckOutcome contracts(List<AgentCounts> answers, boolean incomplete) {
        if (incomplete || answers.stream().anyMatch(a -> a == null)) {
            return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        long total = answers.stream()
                .mapToLong(a -> (long) a.agreements() + a.negotiations())
                .sum();
        if (total > 0) {
            return CheckOutcome.failed(Check.ACTIVE_CONTRACTS, (int) Math.min(Integer.MAX_VALUE, total));
        }
        return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED);
    }

    public static CheckOutcome resourceDescriptions(Integer active) {
        if (active == null) {
            return CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
        }
        if (active > 0) {
            return CheckOutcome.failed(Check.ACTIVE_RESOURCE_DESCRIPTIONS, active);
        }
        return CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.PASSED);
    }

    /** An ordinary attempt stops on any FAILED or NOT_POSSIBLE check. */
    public static boolean stops(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED || c.outcome() == Outcome.NOT_POSSIBLE);
    }

    /** A confirmed forced request stops only on a FAILED check (F2, AD-20). */
    public static boolean stopsForced(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED);
    }

    /** A stopped attempt can be forced when it has a NOT_POSSIBLE check and no FAILED check (F2). */
    public static boolean forceable(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.NOT_POSSIBLE)
                && checks.stream().noneMatch(c -> c.outcome() == Outcome.FAILED);
    }
}
