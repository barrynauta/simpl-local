package eu.europa.ec.simpl.offboarding.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.offboarding.domain.Enums.CheckType;
import eu.europa.ec.simpl.offboarding.domain.Enums.Outcome;

/** The outcome of one check; activeCount only with FAILED (OFFB-8/AC9). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckOutcome(CheckType check, Outcome outcome, Integer activeCount) {

    public CheckOutcome {
        if (outcome == Outcome.FAILED && (activeCount == null || activeCount < 1)) {
            throw new IllegalArgumentException("FAILED needs an activeCount of at least 1");
        }
        if (outcome != Outcome.FAILED) {
            activeCount = null;
        }
    }

    public static CheckOutcome of(CheckType check, Outcome outcome) {
        return new CheckOutcome(check, outcome, null);
    }

    public static CheckOutcome counted(CheckType check, int count) {
        return count > 0 ? new CheckOutcome(check, Outcome.FAILED, count) : of(check, Outcome.PASSED);
    }

    /** True when the check does not stop the attempt (PASSED or NOT_APPLICABLE). */
    public boolean passes() {
        return outcome == Outcome.PASSED || outcome == Outcome.NOT_APPLICABLE;
    }
}
