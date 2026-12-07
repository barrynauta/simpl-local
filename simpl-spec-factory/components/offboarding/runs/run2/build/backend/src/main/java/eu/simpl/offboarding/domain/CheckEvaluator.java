package eu.simpl.offboarding.domain;

import eu.simpl.offboarding.domain.Types.Agent;
import eu.simpl.offboarding.domain.Types.CheckOutcome;
import eu.simpl.offboarding.domain.Types.CheckType;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.Outcome;
import eu.simpl.offboarding.domain.Types.ParticipantRole;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure rules of the two checks (AD-07, AD-08, AD-09, decision 3, C3, C4, A18, A28, A40, OB-R14).
 */
public final class CheckEvaluator {

    private CheckEvaluator() {
    }

    /** The agents to ask and whether any recorded agent is left out. */
    public record AgentSelection(List<String> toAsk, boolean anyNotAsked) {
    }

    /** What an agent answered. A null count means the check could not be performed for it. */
    public record AgentAnswer(Integer activeCount) {
        public static AgentAnswer notPossible() {
            return new AgentAnswer(null);
        }

        public boolean possible() {
            return activeCount != null;
        }
    }

    /**
     * Picks the distinct tier2Fqdn (lower case) whose latest credential is VALID, in list order, at most
     * {@code maxAgents}. An agent not VALID, or one beyond the limit, makes the selection incomplete.
     */
    public static AgentSelection selectAgents(List<Agent> agents, int maxAgents) {
        Set<String> valid = new LinkedHashSet<>();
        boolean notAsked = false;
        for (Agent agent : agents) {
            String fqdn = agent.tier2Fqdn() == null ? "" : agent.tier2Fqdn().toLowerCase(Locale.ROOT);
            if (agent.credentialStatus() == CredentialStatus.VALID && !fqdn.isEmpty()) {
                valid.add(fqdn);
            } else {
                notAsked = true;
            }
        }
        List<String> toAsk = new ArrayList<>();
        for (String fqdn : valid) {
            if (toAsk.size() < maxAgents) {
                toAsk.add(fqdn);
            } else {
                notAsked = true;
            }
        }
        return new AgentSelection(List.copyOf(toAsk), notAsked);
    }

    /**
     * The contract check outcome.
     *
     * @param agentsRecorded whether the participant has any recorded agent
     * @param heldAnyCredential true, false, or null when the credential lists could not be read
     */
    public static CheckOutcome contractOutcome(boolean agentsRecorded, AgentSelection selection,
                                               Map<String, AgentAnswer> answers, Boolean heldAnyCredential) {
        if (!agentsRecorded) {
            if (Boolean.FALSE.equals(heldAnyCredential)) {
                return CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_APPLICABLE);
            }
            return CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        boolean complete = !selection.anyNotAsked() && !selection.toAsk().isEmpty();
        int total = 0;
        for (String fqdn : selection.toAsk()) {
            AgentAnswer answer = answers.get(fqdn);
            if (answer == null || !answer.possible()) {
                complete = false;
            } else {
                total += answer.activeCount();
            }
        }
        if (!complete) {
            return CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
        }
        return total > 0 ? CheckOutcome.failed(CheckType.ACTIVE_CONTRACTS, total)
                : CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.PASSED);
    }

    /** Whether the Catalogue must be called (OB-R14, A18, F6). */
    public static boolean resourceCheckApplies(Set<ParticipantRole> roles, boolean agentsRecorded,
                                               Boolean heldAnyCredential) {
        boolean provider = roles == null || roles.isEmpty() || roles.contains(ParticipantRole.PROVIDER);
        if (!provider) {
            return false;
        }
        return agentsRecorded || !Boolean.FALSE.equals(heldAnyCredential);
    }

    /** The resource description check outcome from the Catalogue count; null means not possible. */
    public static CheckOutcome resourceOutcome(Integer active) {
        if (active == null) {
            return CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
        }
        return active > 0 ? CheckOutcome.failed(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, active)
                : CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.PASSED);
    }

    /** Not applicable resource check. */
    public static CheckOutcome resourceNotApplicable() {
        return CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE);
    }

    /** An ordinary attempt stops on any FAILED or NOT_POSSIBLE check. */
    public static boolean stopsOrdinary(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED || c.outcome() == Outcome.NOT_POSSIBLE);
    }

    /** A forced attempt stops only on a FAILED check (F2, F4). */
    public static boolean stopsForced(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED);
    }

    /** A STOPPED attempt can be forced when it has at least one NOT_POSSIBLE and no FAILED check (F2). */
    public static boolean forceable(List<CheckOutcome> checks) {
        boolean notPossible = checks.stream().anyMatch(c -> c.outcome() == Outcome.NOT_POSSIBLE);
        return notPossible && !stopsForced(checks);
    }

    /** Checks all PASSED or NOT_APPLICABLE, and at least one recorded (AD-04, m22). */
    public static boolean allPassed(List<CheckOutcome> checks) {
        return !checks.isEmpty() && checks.stream()
                .allMatch(c -> c.outcome() == Outcome.PASSED || c.outcome() == Outcome.NOT_APPLICABLE);
    }
}
