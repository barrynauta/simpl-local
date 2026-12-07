package eu.simpl.offboarding.domain;

import eu.simpl.offboarding.domain.Participant.Agent;
import eu.simpl.offboarding.domain.Types.Check;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.Outcome;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The rules of the checks (OFFB-5, OFFB-6, OFFB-7, OFFB-8; AD-07 to AD-09, AD-20, A28, C3, C4). */
public final class CheckRules {

    private CheckRules() {
    }

    /** What one asked agent answered. */
    public sealed interface AgentAnswer permits Counted, NotPossible {
    }

    /** A valid ActiveContractSummary. */
    public record Counted(int agreements, int negotiations) implements AgentAnswer {
        public long total() {
            return (long) agreements + negotiations;
        }
    }

    /** The agent could not be asked or gave no valid answer. */
    public record NotPossible(String cause) implements AgentAnswer {
    }

    /** Which agents to ask and whether the check is incomplete before any call. */
    public record AgentSelection(List<String> toAsk, boolean incomplete) {
    }

    /**
     * Picks the distinct host names whose latest credential is VALID, in the order of the agent list,
     * at most maxAgents. A recorded host without a VALID latest credential, or a host beyond the limit,
     * makes the check incomplete (decision 3, O1, A28).
     */
    public static AgentSelection selectAgents(List<Agent> agents, int maxAgents) {
        Map<String, Boolean> byHost = new LinkedHashMap<>();
        for (Agent agent : agents) {
            String host = agent.tier2Fqdn() == null ? "" : agent.tier2Fqdn().toLowerCase(java.util.Locale.ROOT);
            boolean valid = agent.credentialStatus() == CredentialStatus.VALID;
            byHost.merge(host, valid, Boolean::logicalOr);
        }
        List<String> valid = new ArrayList<>();
        boolean incomplete = false;
        for (Map.Entry<String, Boolean> entry : byHost.entrySet()) {
            if (entry.getValue() && !entry.getKey().isEmpty()) {
                valid.add(entry.getKey());
            } else {
                incomplete = true;
            }
        }
        if (valid.size() > maxAgents) {
            incomplete = true;
            valid = new ArrayList<>(valid.subList(0, maxAgents));
        }
        return new AgentSelection(List.copyOf(valid), incomplete);
    }

    /** The credentialIds an agent's server certificate may match (D135). */
    public static Set<String> trustedCredentialIds(List<Agent> agents) {
        Set<String> ids = new LinkedHashSet<>();
        for (Agent agent : agents) {
            if (agent.credentialStatus() == CredentialStatus.VALID && agent.credentialId() != null) {
                ids.add(agent.credentialId());
            }
        }
        return ids;
    }

    /** Contract check outcome over every asked agent (C3: an incomplete count is NOT_POSSIBLE). */
    public static CheckOutcome contractOutcome(List<AgentAnswer> answers, boolean incomplete) {
        if (incomplete) {
            return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        long total = 0;
        for (AgentAnswer answer : answers) {
            if (answer instanceof Counted counted) {
                total += counted.total();
            } else {
                return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
            }
        }
        return CheckOutcome.fromCount(Check.ACTIVE_CONTRACTS, total);
    }

    /** Contract check for a participant without agents: NOT_APPLICABLE only when it never held a credential (A18, A40). */
    public static CheckOutcome contractOutcomeWithoutAgents(boolean neverHeldCredential) {
        return CheckOutcome.of(Check.ACTIVE_CONTRACTS, neverHeldCredential ? Outcome.NOT_APPLICABLE : Outcome.NOT_POSSIBLE);
    }

    /** True when the checks let the change steps run (OB-R04, OB-R08). */
    public static boolean allPassed(List<CheckOutcome> checks) {
        return checks.stream().allMatch(c -> c.outcome() == Outcome.PASSED || c.outcome() == Outcome.NOT_APPLICABLE);
    }

    /** True when a confirmed forced request may go on: no check FAILED (F2). */
    public static boolean noneFailed(List<CheckOutcome> checks) {
        return checks.stream().noneMatch(c -> c.outcome() == Outcome.FAILED);
    }

    /** True when a STOPPED attempt can be forced: at least one NOT_POSSIBLE and no FAILED (F2). */
    public static boolean forceable(List<CheckOutcome> checks) {
        return noneFailed(checks) && checks.stream().anyMatch(c -> c.outcome() == Outcome.NOT_POSSIBLE);
    }
}
