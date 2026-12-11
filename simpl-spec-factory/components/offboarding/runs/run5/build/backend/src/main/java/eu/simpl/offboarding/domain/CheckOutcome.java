package eu.simpl.offboarding.domain;

import eu.simpl.offboarding.domain.Enums.Check;
import eu.simpl.offboarding.domain.Enums.Outcome;

/** Outcome of one check; activeCount only with FAILED (OFFB-8/AC9). */
public record CheckOutcome(Check check, Outcome outcome, Integer activeCount) {
  public CheckOutcome {
    if (outcome == Outcome.FAILED) {
      if (activeCount == null || activeCount < 1) {
        throw new IllegalArgumentException("FAILED needs activeCount >= 1");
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

  /** PASSED or NOT_APPLICABLE: the check let the attempt go on. */
  public boolean passed() {
    return outcome == Outcome.PASSED || outcome == Outcome.NOT_APPLICABLE;
  }
}
