package eu.europa.ec.simpl.offboarding.domain;

import eu.europa.ec.simpl.offboarding.domain.Enums.Outcome;
import java.util.List;

/** Rules over the outcomes of all checks of an attempt. */
public final class Checks {
    private Checks() {}

    /** Every check passed or does not apply. */
    public static boolean allPass(List<CheckOutcome> checks) {
        return checks.stream().allMatch(CheckOutcome::passes);
    }

    /** At least one check found something active. */
    public static boolean anyFailed(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED);
    }

    /** A stop that can be forced: at least one NOT_POSSIBLE and no FAILED check (F2, AD-20). */
    public static boolean forceable(List<CheckOutcome> checks) {
        return !anyFailed(checks) && checks.stream().anyMatch(c -> c.outcome() == Outcome.NOT_POSSIBLE);
    }
}
