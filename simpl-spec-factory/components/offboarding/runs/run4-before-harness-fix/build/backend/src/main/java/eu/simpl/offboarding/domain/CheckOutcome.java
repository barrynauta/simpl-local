package eu.simpl.offboarding.domain;

import eu.simpl.offboarding.domain.Types.Check;
import eu.simpl.offboarding.domain.Types.Outcome;

/** Outcome of one check; activeCount only with FAILED (OFFB-8/AC9). */
public record CheckOutcome(Check check, Outcome outcome, Integer activeCount) {

    public CheckOutcome {
        if (outcome == Outcome.FAILED) {
            if (activeCount == null || activeCount < 1) {
                throw new IllegalArgumentException("FAILED needs an activeCount of at least 1");
            }
        } else {
            activeCount = null;
        }
    }

    public static CheckOutcome of(Check check, Outcome outcome) {
        return new CheckOutcome(check, outcome, null);
    }

    public static CheckOutcome failed(Check check, int count) {
        return new CheckOutcome(check, Outcome.FAILED, count);
    }

    /** PASSED or FAILED from a count of active items. */
    public static CheckOutcome fromCount(Check check, long count) {
        if (count <= 0) {
            return of(check, Outcome.PASSED);
        }
        return failed(check, (int) Math.min(count, Integer.MAX_VALUE));
    }
}
