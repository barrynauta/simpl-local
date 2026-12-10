package eu.europa.ec.simpl.offboarding.domain;

import eu.europa.ec.simpl.offboarding.domain.Enums.CheckType;
import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Outcome;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Which agents the contract check asks, and how their answers make one outcome (OFFB-5, AD-09, A28, A40, C3).
 */
public final class ContractCheckEvaluator {
    private ContractCheckEvaluator() {}

    /** The plan of the contract check: the hosts to ask and whether an agent stays unasked. */
    public record Plan(List<String> hostsToAsk, boolean someAgentNotAsked, boolean noAgents) {}

    /** Plans the check: the first {@code maxAgents} distinct hosts whose latest credential is VALID, in list order. */
    public static Plan plan(List<ParticipantInfo.Agent> agents, int maxAgents) {
        if (agents == null || agents.isEmpty()) {
            return new Plan(List.of(), false, true);
        }
        Set<String> valid = new LinkedHashSet<>();
        Set<String> notValid = new LinkedHashSet<>();
        for (ParticipantInfo.Agent agent : agents) {
            String host = agent.tier2Fqdn() == null ? "" : agent.tier2Fqdn().toLowerCase(java.util.Locale.ROOT);
            if (agent.credentialStatus() == CredentialStatus.VALID) {
                valid.add(host);
            } else {
                notValid.add(host);
            }
        }
        notValid.removeAll(valid);
        List<String> ask = new ArrayList<>(valid);
        boolean overLimit = ask.size() > maxAgents;
        if (overLimit) {
            ask = new ArrayList<>(ask.subList(0, maxAgents));
        }
        return new Plan(List.copyOf(ask), overLimit || !notValid.isEmpty(), false);
    }

    /** The outcome when the participant has no agent: NOT_APPLICABLE only when it never held a credential (A40). */
    public static CheckOutcome withoutAgents(boolean anyCredentialInAnyStatus) {
        return CheckOutcome.of(
                CheckType.ACTIVE_CONTRACTS, anyCredentialInAnyStatus ? Outcome.NOT_POSSIBLE : Outcome.NOT_APPLICABLE);
    }

    /** Combines the agents' answers: one not possible (or an unasked agent) makes NOT_POSSIBLE without count (C3). */
    public static CheckOutcome combine(Plan plan, List<AgentResult> results) {
        if (plan.someAgentNotAsked() || results.size() < plan.hostsToAsk().size()) {
            return CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        int total = 0;
        for (AgentResult result : results) {
            if (!result.possible()) {
                return CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
            }
            total += result.activeCount();
        }
        return CheckOutcome.counted(CheckType.ACTIVE_CONTRACTS, total);
    }
}
