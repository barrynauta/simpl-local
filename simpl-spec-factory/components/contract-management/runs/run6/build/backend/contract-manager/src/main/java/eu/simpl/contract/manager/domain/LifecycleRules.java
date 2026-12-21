package eu.simpl.contract.manager.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The lifecycle transition table of D7: one place for the acting side, the counter-party and the actions offered. */
public final class LifecycleRules {

    /** A state pair lifecycleStatus/processStatus. */
    public record State(LifecycleStatus lifecycle, ProcessStatus process) {}

    private LifecycleRules() {}

    /** The new state of the acting side, or empty when D7 does not allow the action. */
    public static Optional<State> own(Side side, State from, LifecycleAction action) {
        if (!mayAct(side, from, action)) {
            return Optional.empty();
        }
        return Optional.of(
                switch (action) {
                    case REQUEST_REVOCATION -> new State(LifecycleStatus.ACTIVE, ProcessStatus.REVOCATION_REQUESTED);
                    case REQUEST_REACTIVATION ->
                        new State(LifecycleStatus.SUSPENDED, ProcessStatus.REACTIVATION_REQUESTED);
                    default -> common(action);
                });
    }

    /** The new state of the side that receives the counter-party's action, or empty when D7 does not allow it. */
    public static Optional<State> counterparty(Side receiver, State from, LifecycleAction action) {
        Side actor = receiver == Side.PROVIDER ? Side.CONSUMER : Side.PROVIDER;
        if (!actorMay(actor, action) || !receiverStateAllows(from, action)) {
            return Optional.empty();
        }
        return Optional.of(
                switch (action) {
                    case REQUEST_REVOCATION -> new State(LifecycleStatus.ACTIVE, ProcessStatus.REVOCATION_PENDING);
                    case REQUEST_REACTIVATION ->
                        new State(LifecycleStatus.SUSPENDED, ProcessStatus.REACTIVATION_PENDING);
                    default -> common(action);
                });
    }

    /** True when the side may take the action at all (D44 role check). */
    public static boolean actorMay(Side actor, LifecycleAction action) {
        return switch (action) {
            case SUSPEND, REACTIVATE, TERMINATE -> actor == Side.PROVIDER;
            case REQUEST_REACTIVATION -> actor == Side.CONSUMER;
            default -> true;
        };
    }

    public static boolean reasonRequired(LifecycleAction action) {
        return action != LifecycleAction.ACCEPT_REVOCATION && action != LifecycleAction.REACTIVATE;
    }

    /** The lifecycle actions D7 allows now for this side (D21 availableActions). */
    public static List<LifecycleAction> allowed(Side side, State from) {
        List<LifecycleAction> result = new ArrayList<>();
        for (LifecycleAction action : LifecycleAction.values()) {
            if (mayAct(side, from, action)) {
                result.add(action);
            }
        }
        return result;
    }

    static boolean mayAct(Side side, State from, LifecycleAction action) {
        if (!actorMay(side, action)) {
            return false;
        }
        LifecycleStatus l = from.lifecycle();
        ProcessStatus p = from.process();
        return switch (action) {
            case REQUEST_REVOCATION, SUSPEND -> l == LifecycleStatus.ACTIVE && p == ProcessStatus.NONE;
            case ACCEPT_REVOCATION, REJECT_REVOCATION ->
                l == LifecycleStatus.ACTIVE && p == ProcessStatus.REVOCATION_PENDING;
            case REQUEST_REACTIVATION -> l == LifecycleStatus.SUSPENDED && p == ProcessStatus.NONE;
            case REACTIVATE ->
                l == LifecycleStatus.SUSPENDED && (p == ProcessStatus.NONE || p == ProcessStatus.REACTIVATION_PENDING);
            case TERMINATE -> l == LifecycleStatus.ACTIVE || l == LifecycleStatus.SUSPENDED;
        };
    }

    static boolean receiverStateAllows(State from, LifecycleAction action) {
        LifecycleStatus l = from.lifecycle();
        ProcessStatus p = from.process();
        return switch (action) {
            case REQUEST_REVOCATION, SUSPEND -> l == LifecycleStatus.ACTIVE && p == ProcessStatus.NONE;
            case ACCEPT_REVOCATION, REJECT_REVOCATION ->
                l == LifecycleStatus.ACTIVE && p == ProcessStatus.REVOCATION_REQUESTED;
            case REQUEST_REACTIVATION -> l == LifecycleStatus.SUSPENDED && p == ProcessStatus.NONE;
            case REACTIVATE ->
                l == LifecycleStatus.SUSPENDED
                        && (p == ProcessStatus.NONE || p == ProcessStatus.REACTIVATION_REQUESTED);
            case TERMINATE -> l == LifecycleStatus.ACTIVE || l == LifecycleStatus.SUSPENDED;
        };
    }

    private static State common(LifecycleAction action) {
        return switch (action) {
            case ACCEPT_REVOCATION -> new State(LifecycleStatus.REVOKED, ProcessStatus.NONE);
            case REJECT_REVOCATION, REACTIVATE -> new State(LifecycleStatus.ACTIVE, ProcessStatus.NONE);
            case SUSPEND -> new State(LifecycleStatus.SUSPENDED, ProcessStatus.NONE);
            case TERMINATE -> new State(LifecycleStatus.TERMINATED, ProcessStatus.NONE);
            default -> throw new IllegalArgumentException("Not a common transition: " + action);
        };
    }
}
