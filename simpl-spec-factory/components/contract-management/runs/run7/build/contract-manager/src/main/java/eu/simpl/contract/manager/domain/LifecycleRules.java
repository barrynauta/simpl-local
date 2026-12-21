package eu.simpl.contract.manager.domain;

import eu.simpl.contract.manager.domain.Enums.LifecycleAction;
import eu.simpl.contract.manager.domain.Enums.LifecycleStatus;
import eu.simpl.contract.manager.domain.Enums.ProcessStatus;
import eu.simpl.contract.manager.domain.Enums.Side;
import java.util.Optional;

/** The lifecycle transitions of D7, for the acting side and for the counter-party receiving the message. */
public final class LifecycleRules {
    private LifecycleRules() {}

    /** A lifecycle state: lifecycleStatus and processStatus. */
    public record State(LifecycleStatus lifecycle, ProcessStatus process) {}

    private static final State ACTIVE_NONE = new State(LifecycleStatus.ACTIVE, ProcessStatus.NONE);
    private static final State SUSPENDED_NONE = new State(LifecycleStatus.SUSPENDED, ProcessStatus.NONE);
    private static final State TERMINATED_NONE = new State(LifecycleStatus.TERMINATED, ProcessStatus.NONE);
    private static final State REVOKED_NONE = new State(LifecycleStatus.REVOKED, ProcessStatus.NONE);

    /** The sides that may take an action (D7, D44): null means either side. */
    public static Side actor(LifecycleAction action) {
        return switch (action) {
            case SUSPEND, REACTIVATE, TERMINATE -> Side.PROVIDER;
            case REQUEST_REACTIVATION -> Side.CONSUMER;
            default -> null;
        };
    }

    public static boolean mayTake(Side side, LifecycleAction action) {
        Side actor = actor(action);
        return actor == null || actor == side;
    }

    /** The new state of the acting side, or empty when D7 refuses the action (409). */
    public static Optional<State> acting(Side side, State from, LifecycleAction action) {
        if (!mayTake(side, action)) {
            return Optional.empty();
        }
        return Optional.ofNullable(next(
                from,
                action,
                ProcessStatus.REVOCATION_REQUESTED,
                ProcessStatus.REVOCATION_PENDING,
                ProcessStatus.REACTIVATION_REQUESTED,
                ProcessStatus.REACTIVATION_PENDING));
    }

    /**
     * The new state of the counter-party when it receives the action of the other side, or empty when the message
     * does not fit its state (409). The receiving side mirrors the requester's process status.
     */
    public static Optional<State> receiving(State from, LifecycleAction action) {
        return Optional.ofNullable(next(
                from,
                action,
                ProcessStatus.REVOCATION_PENDING,
                ProcessStatus.REVOCATION_REQUESTED,
                ProcessStatus.REACTIVATION_PENDING,
                ProcessStatus.REACTIVATION_REQUESTED));
    }

    /**
     * The shared transition table of D7. The side-specific part is the process status a request sets on this side
     * (mark) and the process status this side needs before it can answer the other side's request (awaited).
     */
    private static State next(
            State from,
            LifecycleAction action,
            ProcessStatus revocationMark,
            ProcessStatus revocationAwaited,
            ProcessStatus reactivationMark,
            ProcessStatus reactivationAwaited) {
        return switch (action) {
            case REQUEST_REVOCATION, ACCEPT_REVOCATION, REJECT_REVOCATION ->
                revocation(from, action, revocationMark, revocationAwaited);
            case SUSPEND, REQUEST_REACTIVATION, REACTIVATE ->
                suspension(from, action, reactivationMark, reactivationAwaited);
            case TERMINATE ->
                from.lifecycle() == LifecycleStatus.ACTIVE || from.lifecycle() == LifecycleStatus.SUSPENDED
                        ? TERMINATED_NONE
                        : null;
        };
    }

    private static State revocation(State from, LifecycleAction action, ProcessStatus mark, ProcessStatus awaited) {
        boolean awaiting = from.lifecycle() == LifecycleStatus.ACTIVE && from.process() == awaited;
        return switch (action) {
            case REQUEST_REVOCATION -> is(from, ACTIVE_NONE) ? new State(LifecycleStatus.ACTIVE, mark) : null;
            case ACCEPT_REVOCATION -> awaiting ? REVOKED_NONE : null;
            default -> awaiting ? ACTIVE_NONE : null;
        };
    }

    private static State suspension(State from, LifecycleAction action, ProcessStatus mark, ProcessStatus awaited) {
        ProcessStatus ps = from.process();
        return switch (action) {
            case SUSPEND -> is(from, ACTIVE_NONE) ? SUSPENDED_NONE : null;
            case REQUEST_REACTIVATION -> is(from, SUSPENDED_NONE) ? new State(LifecycleStatus.SUSPENDED, mark) : null;
            default ->
                from.lifecycle() == LifecycleStatus.SUSPENDED && (ps == ProcessStatus.NONE || ps == awaited)
                        ? ACTIVE_NONE
                        : null;
        };
    }

    private static boolean is(State a, State b) {
        return a.lifecycle() == b.lifecycle() && a.process() == b.process();
    }
}
