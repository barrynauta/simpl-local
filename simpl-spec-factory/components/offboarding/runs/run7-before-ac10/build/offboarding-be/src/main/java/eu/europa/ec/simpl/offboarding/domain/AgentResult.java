package eu.europa.ec.simpl.offboarding.domain;

/** The answer of one agent's contract manager: a count, or not possible. */
public record AgentResult(String tier2Fqdn, boolean possible, int activeCount, String failure) {

    public static AgentResult counted(String host, int agreements, int negotiations) {
        return new AgentResult(host, true, agreements + negotiations, null);
    }

    public static AgentResult notPossible(String host, String failure) {
        return new AgentResult(host, false, 0, failure);
    }
}
