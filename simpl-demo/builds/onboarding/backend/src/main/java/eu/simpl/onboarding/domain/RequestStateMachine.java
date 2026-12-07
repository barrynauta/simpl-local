package eu.simpl.onboarding.domain;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The onboarding request state machine (D7). It is defined once here; every status change goes through
 * {@link #next(RequestStatus, RequestAction)}. A transition that is not in the table is refused (409 invalidState).
 */
public final class RequestStateMachine {

    private static final Map<RequestAction, Transition> TABLE = new EnumMap<>(RequestAction.class);

    static {
        put(RequestAction.SUBMIT_TO_EVALUATION, RequestStatus.IN_PROGRESS, RequestStatus.EVALUATING);
        put(RequestAction.SUBMIT_TO_REVIEW, RequestStatus.IN_PROGRESS, RequestStatus.IN_REVIEW);
        put(RequestAction.RETURN_FOR_CORRECTION, RequestStatus.EVALUATING, RequestStatus.IN_PROGRESS);
        put(RequestAction.EVALUATION_TO_REVIEW, RequestStatus.EVALUATING, RequestStatus.IN_REVIEW);
        put(RequestAction.AUTOMATIC_APPROVAL, RequestStatus.EVALUATING, RequestStatus.APPROVED);
        put(RequestAction.STUCK_EVALUATION, RequestStatus.EVALUATING, RequestStatus.IN_REVIEW);
        put(RequestAction.REQUEST_REVISION, RequestStatus.IN_REVIEW, RequestStatus.IN_PROGRESS);
        put(RequestAction.RETRY_FAULT_RULES, RequestStatus.IN_REVIEW, RequestStatus.EVALUATING);
        put(RequestAction.APPROVE, RequestStatus.IN_REVIEW, RequestStatus.APPROVED);
        put(RequestAction.REJECT, RequestStatus.IN_REVIEW, RequestStatus.REJECTED);
        put(RequestAction.EXPIRE, RequestStatus.IN_PROGRESS, RequestStatus.REJECTED);
    }

    private RequestStateMachine() {}

    private static void put(RequestAction action, RequestStatus from, RequestStatus to) {
        TABLE.put(action, new Transition(from, to));
    }

    /** The target status of the action from the given status, or empty when the transition is not allowed. */
    public static Optional<RequestStatus> next(RequestStatus from, RequestAction action) {
        Transition t = TABLE.get(action);
        if (t == null || t.from() != from) {
            return Optional.empty();
        }
        return Optional.of(t.to());
    }

    public static boolean allows(RequestStatus from, RequestAction action) {
        return next(from, action).isPresent();
    }

    private record Transition(RequestStatus from, RequestStatus to) {}
}
