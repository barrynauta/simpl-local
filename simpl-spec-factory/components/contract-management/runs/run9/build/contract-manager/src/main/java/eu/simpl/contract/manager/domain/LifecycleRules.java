package eu.simpl.contract.manager.domain;

import static eu.simpl.contract.manager.domain.LifecycleStatus.ACTIVE;
import static eu.simpl.contract.manager.domain.LifecycleStatus.SUSPENDED;
import static eu.simpl.contract.manager.domain.ProcessStatus.NONE;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** The lifecycle transitions of D7 (glossary table 'Lifecycle actions'), for the acting side and the counter-party. */
public final class LifecycleRules {

    private static final Set<LifecycleAction> PROVIDER_ONLY =
            EnumSet.of(LifecycleAction.SUSPEND, LifecycleAction.REACTIVATE, LifecycleAction.TERMINATE);
    private static final Set<LifecycleAction> CONSUMER_ONLY = EnumSet.of(LifecycleAction.REQUEST_REACTIVATION);
    private static final Set<LifecycleAction> REASON_REQUIRED = EnumSet.of(
            LifecycleAction.REQUEST_REVOCATION,
            LifecycleAction.REJECT_REVOCATION,
            LifecycleAction.SUSPEND,
            LifecycleAction.REQUEST_REACTIVATION,
            LifecycleAction.TERMINATE);

    private LifecycleRules() {}

    public static boolean reasonRequired(LifecycleAction action) {
        return REASON_REQUIRED.contains(action);
    }

    /** True when a party on the given side may take the action at all (D7 'who', D44). */
    public static boolean mayTake(Side actor, LifecycleAction action) {
        if (PROVIDER_ONLY.contains(action)) {
            return actor == Side.PROVIDER;
        }
        if (CONSUMER_ONLY.contains(action)) {
            return actor == Side.CONSUMER;
        }
        return true;
    }

    /** The new state of the acting side, or empty when D7 does not allow the action (409). */
    public static Optional<LifecycleState> act(Side side, LifecycleAction action, LifecycleState from) {
        if (!mayTake(side, action)) {
            return Optional.empty();
        }
        LifecycleStatus l = from.lifecycle();
        ProcessStatus p = from.process();
        LifecycleState to =
                switch (action) {
                    case REQUEST_REVOCATION ->
                        l == ACTIVE && p == NONE ? state(ACTIVE, ProcessStatus.REVOCATION_REQUESTED) : null;
                    case ACCEPT_REVOCATION ->
                        l == ACTIVE && p == ProcessStatus.REVOCATION_PENDING
                                ? state(LifecycleStatus.REVOKED, NONE)
                                : null;
                    case REJECT_REVOCATION ->
                        l == ACTIVE && p == ProcessStatus.REVOCATION_PENDING ? state(ACTIVE, NONE) : null;
                    case SUSPEND -> l == ACTIVE && p == NONE ? state(SUSPENDED, NONE) : null;
                    case REQUEST_REACTIVATION ->
                        l == SUSPENDED && p == NONE ? state(SUSPENDED, ProcessStatus.REACTIVATION_REQUESTED) : null;
                    case REACTIVATE ->
                        l == SUSPENDED && (p == NONE || p == ProcessStatus.REACTIVATION_PENDING)
                                ? state(ACTIVE, NONE)
                                : null;
                    case TERMINATE -> l == ACTIVE || l == SUSPENDED ? state(LifecycleStatus.TERMINATED, NONE) : null;
                };
        return Optional.ofNullable(to);
    }

    /**
     * The new state of the receiving side when the counter-party took the action, or empty when D7
     * does not allow it (409). The sender is on the other side of {@code localSide}.
     */
    public static Optional<LifecycleState> receive(Side localSide, LifecycleAction action, LifecycleState from) {
        LifecycleStatus l = from.lifecycle();
        ProcessStatus p = from.process();
        LifecycleState to =
                switch (action) {
                    case REQUEST_REVOCATION ->
                        l == ACTIVE && p == NONE ? state(ACTIVE, ProcessStatus.REVOCATION_PENDING) : null;
                    case ACCEPT_REVOCATION ->
                        l == ACTIVE && p == ProcessStatus.REVOCATION_REQUESTED
                                ? state(LifecycleStatus.REVOKED, NONE)
                                : null;
                    case REJECT_REVOCATION ->
                        l == ACTIVE && p == ProcessStatus.REVOCATION_REQUESTED ? state(ACTIVE, NONE) : null;
                    case SUSPEND -> l == ACTIVE && p == NONE ? state(SUSPENDED, NONE) : null;
                    case REQUEST_REACTIVATION ->
                        l == SUSPENDED && p == NONE ? state(SUSPENDED, ProcessStatus.REACTIVATION_PENDING) : null;
                    case REACTIVATE ->
                        l == SUSPENDED && (p == NONE || p == ProcessStatus.REACTIVATION_REQUESTED)
                                ? state(ACTIVE, NONE)
                                : null;
                    case TERMINATE -> l == ACTIVE || l == SUSPENDED ? state(LifecycleStatus.TERMINATED, NONE) : null;
                };
        return Optional.ofNullable(to);
    }

    public static Side other(Side side) {
        return side == Side.PROVIDER ? Side.CONSUMER : Side.PROVIDER;
    }

    /** The lifecycle actions D7 allows now for this side and state, in the order of the enum. */
    public static List<LifecycleAction> allowed(Side side, LifecycleState state) {
        List<LifecycleAction> actions = new ArrayList<>();
        for (LifecycleAction action : LifecycleAction.values()) {
            if (act(side, action, state).isPresent()) {
                actions.add(action);
            }
        }
        return actions;
    }

    private static LifecycleState state(LifecycleStatus l, ProcessStatus p) {
        return new LifecycleState(l, p);
    }
}
