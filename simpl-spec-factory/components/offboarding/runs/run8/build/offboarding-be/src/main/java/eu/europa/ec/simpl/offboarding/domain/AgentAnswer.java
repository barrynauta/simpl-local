package eu.europa.ec.simpl.offboarding.domain;

/**
 * What one agent's contract check gave: a count of active items, or not possible.
 *
 * @param possible whether the check could be performed on this agent
 * @param active agreements plus negotiations still active, when possible
 */
public record AgentAnswer(boolean possible, int active) {

    public static AgentAnswer count(int agreements, int negotiations) {
        return new AgentAnswer(true, agreements + negotiations);
    }

    public static AgentAnswer notPossible() {
        return new AgentAnswer(false, 0);
    }
}
