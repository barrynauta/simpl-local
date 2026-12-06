package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.offboarding.domain.CheckRules.AgentAnswer;
import eu.simpl.offboarding.domain.CheckRules.Counted;
import eu.simpl.offboarding.domain.CheckRules.NotPossible;
import eu.simpl.offboarding.domain.Participant.Agent;
import eu.simpl.offboarding.domain.Types.Check;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.Outcome;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CheckRulesTest {

    private static Agent agent(String host, String id, CredentialStatus status) {
        return new Agent(host, id, status);
    }

    private static CheckOutcome pass() {
        return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED);
    }

    private static CheckOutcome na() {
        return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_APPLICABLE);
    }

    private static CheckOutcome np() {
        return CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
    }

    private static CheckOutcome failed() {
        return CheckOutcome.failed(Check.ACTIVE_CONTRACTS, 2);
    }

    @Test
    void selectsDistinctValidHostsInOrderLowercased() {
        var selection = CheckRules.selectAgents(List.of(
                agent("B.example", "a", CredentialStatus.VALID),
                agent("a.example", "b", CredentialStatus.VALID),
                agent("b.EXAMPLE", "c", CredentialStatus.VALID)), 5);
        assertThat(selection.toAsk()).containsExactly("b.example", "a.example");
        assertThat(selection.incomplete()).isFalse();
    }

    @Test
    void hostWithOneValidCredentialIsAsked() {
        var selection = CheckRules.selectAgents(List.of(
                agent("a.example", "a", CredentialStatus.REVOKED),
                agent("a.example", "b", CredentialStatus.VALID)), 5);
        assertThat(selection.toAsk()).containsExactly("a.example");
        assertThat(selection.incomplete()).isFalse();
    }

    @Test
    void hostWithoutValidCredentialMakesIncomplete() {
        var selection = CheckRules.selectAgents(List.of(
                agent("a.example", "a", CredentialStatus.SUSPENDED),
                agent("b.example", "b", CredentialStatus.VALID)), 5);
        assertThat(selection.toAsk()).containsExactly("b.example");
        assertThat(selection.incomplete()).isTrue();
    }

    @Test
    void nullOrEmptyHostMakesIncomplete() {
        var selection = CheckRules.selectAgents(List.of(agent(null, "a", CredentialStatus.VALID)), 5);
        assertThat(selection.toAsk()).isEmpty();
        assertThat(selection.incomplete()).isTrue();
        assertThat(CheckRules.selectAgents(List.of(agent("", "a", CredentialStatus.VALID)), 5).incomplete()).isTrue();
    }

    @Test
    void limitCutsAndMakesIncomplete() {
        List<Agent> agents = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            agents.add(agent("h" + i + ".example", "id" + i, CredentialStatus.VALID));
        }
        var cut = CheckRules.selectAgents(agents, 3);
        assertThat(cut.toAsk()).containsExactly("h0.example", "h1.example", "h2.example");
        assertThat(cut.incomplete()).isTrue();
        var exact = CheckRules.selectAgents(agents, 4);
        assertThat(exact.toAsk()).hasSize(4);
        assertThat(exact.incomplete()).isFalse();
    }

    @Test
    void emptyAgentList() {
        var selection = CheckRules.selectAgents(List.of(), 3);
        assertThat(selection.toAsk()).isEmpty();
        assertThat(selection.incomplete()).isFalse();
    }

    @Test
    void trustedIdsOnlyValidWithId() {
        assertThat(CheckRules.trustedCredentialIds(List.of(
                agent("a.example", "x", CredentialStatus.VALID),
                agent("b.example", "y", CredentialStatus.REVOKED),
                agent("c.example", null, CredentialStatus.VALID),
                agent("d.example", "z", CredentialStatus.VALID)))).containsExactly("x", "z");
    }

    @Test
    void countedTotal() {
        assertThat(new Counted(2, 3).total()).isEqualTo(5);
        assertThat(new Counted(Integer.MAX_VALUE, Integer.MAX_VALUE).total()).isEqualTo(2L * Integer.MAX_VALUE);
    }

    @Test
    void contractOutcome() {
        assertThat(CheckRules.contractOutcome(List.of(new Counted(0, 0), new Counted(0, 0)), false).outcome()).isEqualTo(Outcome.PASSED);
        CheckOutcome failed = CheckRules.contractOutcome(List.of(new Counted(1, 0), new Counted(0, 2)), false);
        assertThat(failed.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(failed.activeCount()).isEqualTo(3);
        assertThat(failed.check()).isEqualTo(Check.ACTIVE_CONTRACTS);
        List<AgentAnswer> mixed = List.of(new Counted(5, 0), new NotPossible("x"));
        assertThat(CheckRules.contractOutcome(mixed, false).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckRules.contractOutcome(List.of(new Counted(5, 0)), true).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(CheckRules.contractOutcome(List.of(), false).outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void contractWithoutAgents() {
        CheckOutcome never = CheckRules.contractOutcomeWithoutAgents(true);
        assertThat(never.outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
        assertThat(never.check()).isEqualTo(Check.ACTIVE_CONTRACTS);
        assertThat(CheckRules.contractOutcomeWithoutAgents(false).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    }

    @Test
    void allPassed() {
        assertThat(CheckRules.allPassed(List.of(pass(), na()))).isTrue();
        assertThat(CheckRules.allPassed(List.of(pass(), np()))).isFalse();
        assertThat(CheckRules.allPassed(List.of(failed(), pass()))).isFalse();
        assertThat(CheckRules.allPassed(List.of())).isTrue();
    }

    @Test
    void noneFailed() {
        assertThat(CheckRules.noneFailed(List.of(pass(), np()))).isTrue();
        assertThat(CheckRules.noneFailed(List.of(np(), failed()))).isFalse();
        assertThat(CheckRules.noneFailed(List.of())).isTrue();
    }

    @Test
    void forceable() {
        assertThat(CheckRules.forceable(List.of(pass(), np()))).isTrue();
        assertThat(CheckRules.forceable(List.of(np(), failed()))).isFalse();
        assertThat(CheckRules.forceable(List.of(pass(), na()))).isFalse();
        assertThat(CheckRules.forceable(List.of())).isFalse();
    }
}
