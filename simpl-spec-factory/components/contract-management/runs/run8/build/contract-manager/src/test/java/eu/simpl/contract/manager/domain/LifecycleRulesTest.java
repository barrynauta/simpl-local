package eu.simpl.contract.manager.domain;

import static eu.simpl.contract.manager.domain.LifecycleAction.*;
import static eu.simpl.contract.manager.domain.LifecycleStatus.ACTIVE;
import static eu.simpl.contract.manager.domain.LifecycleStatus.SUSPENDED;
import static eu.simpl.contract.manager.domain.ProcessStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LifecycleRulesTest {

    private static LifecycleState state(LifecycleStatus l, ProcessStatus p) {
        return new LifecycleState(l, p);
    }

    @Test
    void reasonIsRequiredExactlyForTheDecidedActions() {
        assertThat(LifecycleRules.reasonRequired(REQUEST_REVOCATION)).isTrue();
        assertThat(LifecycleRules.reasonRequired(REJECT_REVOCATION)).isTrue();
        assertThat(LifecycleRules.reasonRequired(SUSPEND)).isTrue();
        assertThat(LifecycleRules.reasonRequired(REQUEST_REACTIVATION)).isTrue();
        assertThat(LifecycleRules.reasonRequired(TERMINATE)).isTrue();
        assertThat(LifecycleRules.reasonRequired(ACCEPT_REVOCATION)).isFalse();
        assertThat(LifecycleRules.reasonRequired(REACTIVATE)).isFalse();
    }

    @Test
    void providerOnlyAndConsumerOnlyActions() {
        for (LifecycleAction a : List.of(SUSPEND, REACTIVATE, TERMINATE)) {
            assertThat(LifecycleRules.partyMayTake(Side.PROVIDER, a)).isTrue();
            assertThat(LifecycleRules.partyMayTake(Side.CONSUMER, a)).isFalse();
        }
        assertThat(LifecycleRules.partyMayTake(Side.CONSUMER, REQUEST_REACTIVATION))
                .isTrue();
        assertThat(LifecycleRules.partyMayTake(Side.PROVIDER, REQUEST_REACTIVATION))
                .isFalse();
        assertThat(LifecycleRules.partyMayTake(Side.CONSUMER, REQUEST_REVOCATION))
                .isTrue();
        assertThat(LifecycleRules.partyMayTake(Side.PROVIDER, REQUEST_REVOCATION))
                .isTrue();
    }

    @Test
    void revocationRoundTrip() {
        LifecycleState active = state(ACTIVE, NONE);
        assertThat(LifecycleRules.onActingSide(Side.CONSUMER, active, REQUEST_REVOCATION))
                .contains(state(ACTIVE, REVOCATION_REQUESTED));
        assertThat(LifecycleRules.onCounterpartySide(Side.PROVIDER, active, REQUEST_REVOCATION))
                .contains(state(ACTIVE, REVOCATION_PENDING));
        LifecycleState pending = state(ACTIVE, REVOCATION_PENDING);
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, pending, ACCEPT_REVOCATION))
                .contains(state(LifecycleStatus.REVOKED, NONE));
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, pending, REJECT_REVOCATION))
                .contains(state(ACTIVE, NONE));
        LifecycleState requested = state(ACTIVE, REVOCATION_REQUESTED);
        assertThat(LifecycleRules.onCounterpartySide(Side.CONSUMER, requested, ACCEPT_REVOCATION))
                .contains(state(LifecycleStatus.REVOKED, NONE));
        assertThat(LifecycleRules.onCounterpartySide(Side.CONSUMER, requested, REJECT_REVOCATION))
                .contains(state(ACTIVE, NONE));
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, requested, ACCEPT_REVOCATION))
                .isEmpty();
        assertThat(LifecycleRules.onCounterpartySide(Side.CONSUMER, pending, ACCEPT_REVOCATION))
                .isEmpty();
        assertThat(LifecycleRules.onActingSide(Side.CONSUMER, requested, REQUEST_REVOCATION))
                .isEmpty();
    }

    @Test
    void suspensionAndReactivation() {
        LifecycleState active = state(ACTIVE, NONE);
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, active, SUSPEND)).contains(state(SUSPENDED, NONE));
        assertThat(LifecycleRules.onCounterpartySide(Side.CONSUMER, active, SUSPEND))
                .contains(state(SUSPENDED, NONE));
        assertThat(LifecycleRules.onActingSide(Side.CONSUMER, active, SUSPEND)).isEmpty();
        assertThat(LifecycleRules.onCounterpartySide(Side.PROVIDER, active, SUSPEND))
                .isEmpty();
        LifecycleState suspended = state(SUSPENDED, NONE);
        assertThat(LifecycleRules.onActingSide(Side.CONSUMER, suspended, REQUEST_REACTIVATION))
                .contains(state(SUSPENDED, REACTIVATION_REQUESTED));
        assertThat(LifecycleRules.onCounterpartySide(Side.PROVIDER, suspended, REQUEST_REACTIVATION))
                .contains(state(SUSPENDED, REACTIVATION_PENDING));
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, state(SUSPENDED, REACTIVATION_PENDING), REACTIVATE))
                .contains(state(ACTIVE, NONE));
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, suspended, REACTIVATE))
                .contains(state(ACTIVE, NONE));
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, state(SUSPENDED, REACTIVATION_REQUESTED), REACTIVATE))
                .isEmpty();
        assertThat(LifecycleRules.onCounterpartySide(
                        Side.CONSUMER, state(SUSPENDED, REACTIVATION_REQUESTED), REACTIVATE))
                .contains(state(ACTIVE, NONE));
        assertThat(LifecycleRules.onCounterpartySide(Side.CONSUMER, suspended, REACTIVATE))
                .contains(state(ACTIVE, NONE));
        assertThat(LifecycleRules.onCounterpartySide(Side.CONSUMER, state(SUSPENDED, REACTIVATION_PENDING), REACTIVATE))
                .isEmpty();
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, active, REACTIVATE))
                .isEmpty();
        assertThat(LifecycleRules.onCounterpartySide(Side.CONSUMER, active, REACTIVATE))
                .isEmpty();
        assertThat(LifecycleRules.onActingSide(Side.CONSUMER, active, REQUEST_REACTIVATION))
                .isEmpty();
    }

    @Test
    void terminationOnlyFromOpenStates() {
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, state(ACTIVE, NONE), TERMINATE))
                .contains(state(LifecycleStatus.TERMINATED, NONE));
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, state(SUSPENDED, NONE), TERMINATE))
                .contains(state(LifecycleStatus.TERMINATED, NONE));
        assertThat(LifecycleRules.onCounterpartySide(Side.CONSUMER, state(SUSPENDED, NONE), TERMINATE))
                .contains(state(LifecycleStatus.TERMINATED, NONE));
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, state(LifecycleStatus.REVOKED, NONE), TERMINATE))
                .isEmpty();
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, state(LifecycleStatus.PENDING, NONE), TERMINATE))
                .isEmpty();
    }

    @ParameterizedTest
    @EnumSource(LifecycleAction.class)
    void nothingIsPossibleOnARevokedContract(LifecycleAction action) {
        LifecycleState revoked = state(LifecycleStatus.REVOKED, NONE);
        assertThat(LifecycleRules.onActingSide(Side.PROVIDER, revoked, action)).isEqualTo(Optional.empty());
        assertThat(LifecycleRules.onActingSide(Side.CONSUMER, revoked, action)).isEqualTo(Optional.empty());
    }

    @Test
    void availableActionsPerSide() {
        assertThat(LifecycleRules.lifecycleActions(Side.PROVIDER, state(ACTIVE, NONE)))
                .containsExactly(
                        AvailableAction.REQUEST_REVOCATION, AvailableAction.SUSPEND, AvailableAction.TERMINATE);
        assertThat(LifecycleRules.lifecycleActions(Side.CONSUMER, state(ACTIVE, NONE)))
                .containsExactly(AvailableAction.REQUEST_REVOCATION);
        assertThat(LifecycleRules.lifecycleActions(Side.CONSUMER, state(SUSPENDED, NONE)))
                .containsExactly(AvailableAction.REQUEST_REACTIVATION);
        assertThat(LifecycleRules.lifecycleActions(Side.PROVIDER, state(LifecycleStatus.TERMINATED, NONE)))
                .isEmpty();
    }
}
