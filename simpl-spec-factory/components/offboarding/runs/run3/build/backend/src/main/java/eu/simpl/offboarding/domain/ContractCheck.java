package eu.simpl.offboarding.domain;

import eu.simpl.offboarding.domain.Model.Agent;
import eu.simpl.offboarding.domain.Model.Check;
import eu.simpl.offboarding.domain.Model.CheckOutcome;
import eu.simpl.offboarding.domain.Model.Outcome;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Picks the agents to ask and evaluates the ACTIVE_CONTRACTS check (AD-07, AD-09, C3, C4, decision 3, A28, O1).
 */
public final class ContractCheck {
    private ContractCheck() {
    }

    /** The plan: which hosts to ask, and whether some agent is left out (makes the check NOT_POSSIBLE). */
    public record Plan(List<String> hostsToAsk, boolean incomplete) {
    }

    /** Hosts whose latest credential is VALID, distinct, in list order, at most maxAgents of them. */
    public static Plan plan(List<Agent> agents, int maxAgents) {
        Set<String> valid = new LinkedHashSet<>();
        Set<String> other = new LinkedHashSet<>();
        for (Agent a : agents) {
            String host = a.tier2Fqdn() == null ? "" : a.tier2Fqdn().toLowerCase();
            if ("VALID".equals(a.credentialStatus())) {
                valid.add(host);
            } else {
                other.add(host);
            }
        }
        other.removeAll(valid);
        List<String> ask = new ArrayList<>(valid);
        boolean incomplete = !other.isEmpty();
        if (ask.size() > maxAgents) {
            ask = new ArrayList<>(ask.subList(0, maxAgents));
            incomplete = true;
        }
        return new Plan(ask, incomplete);
    }

    /**
     * Evaluates the check. results maps host to the active count (agreements plus negotiations), or null when the
     * agent could not be asked or gave no valid answer.
     */
    public static CheckOutcome evaluate(Plan plan, Map<String, Integer> results) {
        if (plan.incomplete()) {
            return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        int total = 0;
        for (String host : plan.hostsToAsk()) {
            Integer count = results.get(host);
            if (count == null) {
                return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
            }
            total += count;
        }
        return total > 0 ? CheckOutcome.failed(Check.ACTIVE_CONTRACTS, total)
                : CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED);
    }

    /** The resource description check from the Catalogue count, or null for an unusable answer. */
    public static CheckOutcome resourceDescriptions(Integer active) {
        if (active == null) {
            return CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
        }
        return active > 0 ? CheckOutcome.failed(Check.ACTIVE_RESOURCE_DESCRIPTIONS, active)
                : CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.PASSED);
    }
}
