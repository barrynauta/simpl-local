package eu.simpl.offboarding.domain;

/** What one agent answered to the contract check: a count, or not possible. */
public record AgentAnswer(boolean possible, int activeCount) {
  public static AgentAnswer count(int agreements, int negotiations) {
    return new AgentAnswer(true, agreements + negotiations);
  }

  public static AgentAnswer notPossible() {
    return new AgentAnswer(false, 0);
  }
}
