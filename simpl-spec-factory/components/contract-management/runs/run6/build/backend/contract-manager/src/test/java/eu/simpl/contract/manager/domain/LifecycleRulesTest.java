package eu.simpl.contract.manager.domain;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.manager.domain.LifecycleRules.State;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The D7 transition table, row by row. */
class LifecycleRulesTest {

    static State s(String l, String p) {
        return new State(LifecycleStatus.valueOf(l), ProcessStatus.valueOf(p));
    }

    @ParameterizedTest(name = "{0} {1}/{2} {3} -> {4}/{5}")
    @CsvSource({
        "PROVIDER, ACTIVE, NONE, SUSPEND, SUSPENDED, NONE",
        "PROVIDER, ACTIVE, NONE, TERMINATE, TERMINATED, NONE",
        "PROVIDER, SUSPENDED, NONE, TERMINATE, TERMINATED, NONE",
        "PROVIDER, SUSPENDED, NONE, REACTIVATE, ACTIVE, NONE",
        "PROVIDER, SUSPENDED, REACTIVATION_PENDING, REACTIVATE, ACTIVE, NONE",
        "PROVIDER, ACTIVE, NONE, REQUEST_REVOCATION, ACTIVE, REVOCATION_REQUESTED",
        "CONSUMER, ACTIVE, NONE, REQUEST_REVOCATION, ACTIVE, REVOCATION_REQUESTED",
        "CONSUMER, SUSPENDED, NONE, REQUEST_REACTIVATION, SUSPENDED, REACTIVATION_REQUESTED",
        "CONSUMER, ACTIVE, REVOCATION_PENDING, ACCEPT_REVOCATION, REVOKED, NONE",
        "PROVIDER, ACTIVE, REVOCATION_PENDING, REJECT_REVOCATION, ACTIVE, NONE",
    })
    void ownTransitions(String side, String l, String p, String action, String nl, String np) {
        assertThat(LifecycleRules.own(Side.valueOf(side), s(l, p), LifecycleAction.valueOf(action)))
                .contains(s(nl, np));
    }

    @ParameterizedTest(name = "{0} {1}/{2} {3} refused")
    @CsvSource({
        "CONSUMER, ACTIVE, NONE, SUSPEND",
        "CONSUMER, ACTIVE, NONE, TERMINATE",
        "CONSUMER, SUSPENDED, NONE, REACTIVATE",
        "PROVIDER, SUSPENDED, NONE, REQUEST_REACTIVATION",
        "PROVIDER, SUSPENDED, NONE, SUSPEND",
        "PROVIDER, ACTIVE, REVOCATION_REQUESTED, SUSPEND",
        "PROVIDER, ACTIVE, NONE, ACCEPT_REVOCATION",
        "PROVIDER, ACTIVE, REVOCATION_REQUESTED, ACCEPT_REVOCATION",
        "PROVIDER, ACTIVE, NONE, REACTIVATE",
        "PROVIDER, SUSPENDED, REACTIVATION_REQUESTED, REACTIVATE",
        "PROVIDER, TERMINATED, NONE, TERMINATE",
        "PROVIDER, REVOKED, NONE, TERMINATE",
        "PROVIDER, PENDING, NONE, TERMINATE",
        "CONSUMER, SUSPENDED, REACTIVATION_REQUESTED, REQUEST_REACTIVATION",
        "CONSUMER, ACTIVE, REVOCATION_REQUESTED, REQUEST_REVOCATION",
    })
    void ownRefusals(String side, String l, String p, String action) {
        assertThat(LifecycleRules.own(Side.valueOf(side), s(l, p), LifecycleAction.valueOf(action)))
                .isEmpty();
    }

    @ParameterizedTest(name = "receiver {0} {1}/{2} {3} -> {4}/{5}")
    @CsvSource({
        "CONSUMER, ACTIVE, NONE, SUSPEND, SUSPENDED, NONE",
        "CONSUMER, SUSPENDED, NONE, TERMINATE, TERMINATED, NONE",
        "CONSUMER, SUSPENDED, REACTIVATION_REQUESTED, REACTIVATE, ACTIVE, NONE",
        "CONSUMER, SUSPENDED, NONE, REACTIVATE, ACTIVE, NONE",
        "PROVIDER, ACTIVE, NONE, REQUEST_REVOCATION, ACTIVE, REVOCATION_PENDING",
        "CONSUMER, ACTIVE, NONE, REQUEST_REVOCATION, ACTIVE, REVOCATION_PENDING",
        "PROVIDER, SUSPENDED, NONE, REQUEST_REACTIVATION, SUSPENDED, REACTIVATION_PENDING",
        "CONSUMER, ACTIVE, REVOCATION_REQUESTED, ACCEPT_REVOCATION, REVOKED, NONE",
        "PROVIDER, ACTIVE, REVOCATION_REQUESTED, REJECT_REVOCATION, ACTIVE, NONE",
    })
    void counterpartyTransitions(String receiver, String l, String p, String action, String nl, String np) {
        assertThat(LifecycleRules.counterparty(Side.valueOf(receiver), s(l, p), LifecycleAction.valueOf(action)))
                .contains(s(nl, np));
    }

    @ParameterizedTest(name = "receiver {0} {1}/{2} {3} refused")
    @CsvSource({
        "PROVIDER, ACTIVE, NONE, SUSPEND",
        "CONSUMER, SUSPENDED, NONE, REQUEST_REACTIVATION",
        "CONSUMER, ACTIVE, NONE, ACCEPT_REVOCATION",
        "CONSUMER, ACTIVE, REVOCATION_PENDING, ACCEPT_REVOCATION",
        "PROVIDER, ACTIVE, REVOCATION_REQUESTED, REQUEST_REVOCATION",
        "CONSUMER, ACTIVE, NONE, REACTIVATE",
        "CONSUMER, SUSPENDED, REACTIVATION_PENDING, REACTIVATE",
        "CONSUMER, TERMINATED, NONE, TERMINATE",
        "PROVIDER, ACTIVE, NONE, REQUEST_REACTIVATION",
        "CONSUMER, SUSPENDED, NONE, SUSPEND",
    })
    void counterpartyRefusals(String receiver, String l, String p, String action) {
        assertThat(LifecycleRules.counterparty(Side.valueOf(receiver), s(l, p), LifecycleAction.valueOf(action)))
                .isEmpty();
    }

    @Test
    void allowedListsTheActionsOfTheState() {
        assertThat(LifecycleRules.allowed(Side.PROVIDER, s("ACTIVE", "NONE")))
                .containsExactly(
                        LifecycleAction.REQUEST_REVOCATION, LifecycleAction.SUSPEND, LifecycleAction.TERMINATE);
        assertThat(LifecycleRules.allowed(Side.CONSUMER, s("ACTIVE", "NONE")))
                .containsExactly(LifecycleAction.REQUEST_REVOCATION);
        assertThat(LifecycleRules.allowed(Side.CONSUMER, s("SUSPENDED", "NONE")))
                .containsExactly(LifecycleAction.REQUEST_REACTIVATION);
        assertThat(LifecycleRules.allowed(Side.PROVIDER, s("TERMINATED", "NONE")))
                .isEmpty();
    }

    @Test
    void reasonsAndActors() {
        assertThat(LifecycleRules.reasonRequired(LifecycleAction.ACCEPT_REVOCATION))
                .isFalse();
        assertThat(LifecycleRules.reasonRequired(LifecycleAction.REACTIVATE)).isFalse();
        assertThat(LifecycleRules.reasonRequired(LifecycleAction.SUSPEND)).isTrue();
        assertThat(LifecycleRules.reasonRequired(LifecycleAction.REJECT_REVOCATION))
                .isTrue();
        assertThat(LifecycleRules.actorMay(Side.CONSUMER, LifecycleAction.REQUEST_REACTIVATION))
                .isTrue();
        assertThat(LifecycleRules.actorMay(Side.PROVIDER, LifecycleAction.REQUEST_REACTIVATION))
                .isFalse();
        assertThat(LifecycleRules.actorMay(Side.CONSUMER, LifecycleAction.ACCEPT_REVOCATION))
                .isTrue();
        assertThat(Optional.of(1)).isPresent();
    }
}
