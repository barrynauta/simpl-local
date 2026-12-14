package eu.europa.ec.simpl.offboarding.domain;

/**
 * The outcome of one check; activeCount is present exactly when the outcome is FAILED.
 *
 * @param check the check
 * @param outcome the outcome
 * @param activeCount the number of active items, only for FAILED
 */
public record CheckOutcome(CheckType check, Outcome outcome, Integer activeCount) {

    public CheckOutcome {
        if (outcome == Outcome.FAILED && (activeCount == null || activeCount < 1)) {
            throw new IllegalArgumentException("FAILED needs an activeCount of at least 1");
        }
        if (outcome != Outcome.FAILED && activeCount != null) {
            throw new IllegalArgumentException("activeCount only with FAILED");
        }
    }

    public static CheckOutcome of(CheckType check, Outcome outcome) {
        return new CheckOutcome(check, outcome, null);
    }

    public static CheckOutcome counted(CheckType check, int active) {
        return active > 0 ? new CheckOutcome(check, Outcome.FAILED, active) : of(check, Outcome.PASSED);
    }
}
