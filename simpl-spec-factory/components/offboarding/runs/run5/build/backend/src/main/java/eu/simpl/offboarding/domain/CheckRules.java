package eu.simpl.offboarding.domain;

import eu.simpl.offboarding.domain.Enums.Check;
import eu.simpl.offboarding.domain.Enums.Outcome;
import java.util.List;

/**
 * Evaluation rules of the checks (AD-09, C3, C5, A28, A40, F2, D152).
 */
public final class CheckRules {
  private CheckRules() {}

  /**
   * ACTIVE_CONTRACTS over the agents asked.
   *
   * @param answers the answers of the agents that were asked
   * @param someAgentNotAsked an agent was recorded but not asked (latest credential not VALID, or beyond the limit)
   */
  public static CheckOutcome contracts(List<AgentAnswer> answers, boolean someAgentNotAsked) {
    if (someAgentNotAsked || answers.isEmpty()) {
      return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
    }
    int total = 0;
    for (AgentAnswer a : answers) {
      if (!a.possible()) {
        return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
      }
      total += a.activeCount();
    }
    return total > 0
        ? CheckOutcome.failed(Check.ACTIVE_CONTRACTS, total)
        : CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED);
  }

  /** ACTIVE_CONTRACTS for a participant without agents (A18, decision 3, A40). */
  public static CheckOutcome contractsWithoutAgents(Boolean holdsAnyCredential) {
    if (holdsAnyCredential == null || holdsAnyCredential) {
      return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
    }
    return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_APPLICABLE);
  }

  /** ACTIVE_RESOURCE_DESCRIPTIONS from the Catalogue count; null count means not possible. */
  public static CheckOutcome resourceDescriptions(Integer active) {
    if (active == null || active < 0) {
      return CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
    }
    return active > 0
        ? CheckOutcome.failed(Check.ACTIVE_RESOURCE_DESCRIPTIONS, active)
        : CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.PASSED);
  }

  public static boolean anyFailed(List<CheckOutcome> checks) {
    return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED);
  }

  public static boolean allPassed(List<CheckOutcome> checks) {
    return checks.stream().allMatch(CheckOutcome::passed);
  }

  /** F2: a stopped attempt can be forced when at least one check is NOT_POSSIBLE and none FAILED. */
  public static boolean forceable(List<CheckOutcome> checks) {
    return !anyFailed(checks) && checks.stream().anyMatch(c -> c.outcome() == Outcome.NOT_POSSIBLE);
  }
}
