package eu.simpl.contract.manager.domain;

import static eu.simpl.contract.manager.domain.LifecycleStatus.ACTIVE;
import static eu.simpl.contract.manager.domain.LifecycleStatus.SUSPENDED;
import static eu.simpl.contract.manager.domain.ProcessStatus.NONE;
import static eu.simpl.contract.manager.domain.ProcessStatus.REACTIVATION_PENDING;
import static eu.simpl.contract.manager.domain.ProcessStatus.REACTIVATION_REQUESTED;
import static eu.simpl.contract.manager.domain.ProcessStatus.REVOCATION_PENDING;
import static eu.simpl.contract.manager.domain.ProcessStatus.REVOCATION_REQUESTED;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** The lifecycle transitions of D7, for the acting side and for the counter-party side, and availableActions (D21). */
public final class LifecycleRules {

    private static final Set<LifecycleAction> REASON_REQUIRED = EnumSet.of(
            LifecycleAction.REQUEST_REVOCATION,
            LifecycleAction.REJECT_REVOCATION,
            LifecycleAction.SUSPEND,
            LifecycleAction.REQUEST_REACTIVATION,
            LifecycleAction.TERMINATE);

    private static final Set<LifecycleAction> PROVIDER_ONLY =
            EnumSet.of(LifecycleAction.SUSPEND, LifecycleAction.REACTIVATE, LifecycleAction.TERMINATE);

    private LifecycleRules() {}

    public static boolean reasonRequired(LifecycleAction action) {
        return REASON_REQUIRED.contains(action);
    }

    /**
     * Tells whether a party in a role may take an action at all (D7, D44).
     *
     * @param actorSide the side of the party that acts
     * @param action the action
     * @return true when allowed for that party
     */
    public static boolean partyMayTake(Side actorSide, LifecycleAction action) {
        if (PROVIDER_ONLY.contains(action)) {
            return actorSide == Side.PROVIDER;
        }
        if (action == LifecycleAction.REQUEST_REACTIVATION) {
            return actorSide == Side.CONSUMER;
        }
        return true;
    }

    /**
     * The new state of the acting side (D7).
     *
     * @param side side of this record, which acts
     * @param state current state
     * @param action action
     * @return the new state, empty when D7 refuses it (409)
     */
    public static Optional<LifecycleState> onActingSide(Side side, LifecycleState state, LifecycleAction action) {
        if (!partyMayTake(side, action)) {
            return Optional.empty();
        }
        return switch (action) {
            case REQUEST_REVOCATION -> when(state, ACTIVE, NONE, ACTIVE, REVOCATION_REQUESTED);
            case ACCEPT_REVOCATION -> when(state, ACTIVE, REVOCATION_PENDING, LifecycleStatus.REVOKED, NONE);
            case REJECT_REVOCATION -> when(state, ACTIVE, REVOCATION_PENDING, ACTIVE, NONE);
            case SUSPEND -> when(state, ACTIVE, NONE, SUSPENDED, NONE);
            case REQUEST_REACTIVATION -> when(state, SUSPENDED, NONE, SUSPENDED, REACTIVATION_REQUESTED);
            case REACTIVATE ->
                state.lifecycle() == SUSPENDED && (state.process() == NONE || state.process() == REACTIVATION_PENDING)
                        ? Optional.of(new LifecycleState(ACTIVE, NONE))
                        : Optional.empty();
            case TERMINATE -> terminate(state);
        };
    }

    /**
     * The new state of the counter-party side when it receives the action (D7, D22 lifecycleMessages).
     *
     * @param side side of this record, which receives
     * @param state current state
     * @param action action taken by the other party
     * @return the new state, empty when D7 refuses it (409)
     */
    public static Optional<LifecycleState> onCounterpartySide(Side side, LifecycleState state, LifecycleAction action) {
        Side actor = side == Side.PROVIDER ? Side.CONSUMER : Side.PROVIDER;
        if (!partyMayTake(actor, action)) {
            return Optional.empty();
        }
        return switch (action) {
            case REQUEST_REVOCATION -> when(state, ACTIVE, NONE, ACTIVE, REVOCATION_PENDING);
            case ACCEPT_REVOCATION -> when(state, ACTIVE, REVOCATION_REQUESTED, LifecycleStatus.REVOKED, NONE);
            case REJECT_REVOCATION -> when(state, ACTIVE, REVOCATION_REQUESTED, ACTIVE, NONE);
            case SUSPEND -> when(state, ACTIVE, NONE, SUSPENDED, NONE);
            case REQUEST_REACTIVATION -> when(state, SUSPENDED, NONE, SUSPENDED, REACTIVATION_PENDING);
            case REACTIVATE ->
                state.lifecycle() == SUSPENDED && (state.process() == NONE || state.process() == REACTIVATION_REQUESTED)
                        ? Optional.of(new LifecycleState(ACTIVE, NONE))
                        : Optional.empty();
            case TERMINATE -> terminate(state);
        };
    }

    /**
     * The lifecycle actions a CONTRACT_WRITE user may take now (D21).
     *
     * @param side side of the record
     * @param state current state
     * @return the actions in D7 order
     */
    public static List<AvailableAction> lifecycleActions(Side side, LifecycleState state) {
        List<AvailableAction> actions = new ArrayList<>();
        for (LifecycleAction action : LifecycleAction.values()) {
            if (onActingSide(side, state, action).isPresent()) {
                actions.add(AvailableAction.valueOf(action.name()));
            }
        }
        return actions;
    }

    private static Optional<LifecycleState> terminate(LifecycleState state) {
        boolean open = state.lifecycle() == ACTIVE || state.lifecycle() == SUSPENDED;
        return open ? Optional.of(new LifecycleState(LifecycleStatus.TERMINATED, NONE)) : Optional.empty();
    }

    private static Optional<LifecycleState> when(
            LifecycleState state,
            LifecycleStatus fromLifecycle,
            ProcessStatus fromProcess,
            LifecycleStatus toLifecycle,
            ProcessStatus toProcess) {
        if (state.lifecycle() == fromLifecycle && state.process() == fromProcess) {
            return Optional.of(new LifecycleState(toLifecycle, toProcess));
        }
        return Optional.empty();
    }
}
