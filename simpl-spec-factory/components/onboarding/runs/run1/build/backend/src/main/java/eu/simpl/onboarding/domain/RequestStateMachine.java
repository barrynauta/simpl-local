package eu.simpl.onboarding.domain;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The one definition of the onboarding request states and transitions (decision D7, glossary state tables, rule DDD-12).
 * Every state-changing operation asks this class; anything not in the table is refused with 409 invalidState.
 */
public final class RequestStateMachine {

    /** Status-changing actions. */
    public enum Transition {
        SUBMIT_TO_EVALUATION,
        SUBMIT_TO_REVIEW,
        EVALUATION_RETURNED_FOR_CORRECTION,
        EVALUATION_TO_REVIEW,
        EVALUATION_APPROVED,
        STUCK_EVALUATION_TO_REVIEW,
        REQUEST_REVISION,
        APPROVE,
        REJECT,
        RETRY_FAULT_RULES,
        EXPIRE
    }

    /** Actions that do not change the status but are only allowed in some states (decision D10, D12, D13, D17, D18). */
    public enum Action {
        APPLICANT_COMMENT,
        NOTARY_COMMENT,
        APPLICANT_DOCUMENT_CHANGE,
        NOTARY_REQUEST_DOCUMENT,
        NOTARY_SET_IDENTITY_ATTRIBUTES,
        NOTARY_SET_EXPIRATION,
        SET_CREDENTIAL_ID,
        APPLICANT_DELETE,
        NOTARY_DELETE,
        RETENTION_DELETE
    }

    private static final Map<Transition, Edge> EDGES = Map.ofEntries(
            Map.entry(Transition.SUBMIT_TO_EVALUATION, edge(OnboardingStatus.IN_PROGRESS, OnboardingStatus.EVALUATING)),
            Map.entry(Transition.SUBMIT_TO_REVIEW, edge(OnboardingStatus.IN_PROGRESS, OnboardingStatus.IN_REVIEW)),
            Map.entry(
                    Transition.EVALUATION_RETURNED_FOR_CORRECTION,
                    edge(OnboardingStatus.EVALUATING, OnboardingStatus.IN_PROGRESS)),
            Map.entry(Transition.EVALUATION_TO_REVIEW, edge(OnboardingStatus.EVALUATING, OnboardingStatus.IN_REVIEW)),
            Map.entry(Transition.EVALUATION_APPROVED, edge(OnboardingStatus.EVALUATING, OnboardingStatus.APPROVED)),
            Map.entry(
                    Transition.STUCK_EVALUATION_TO_REVIEW,
                    edge(OnboardingStatus.EVALUATING, OnboardingStatus.IN_REVIEW)),
            Map.entry(Transition.REQUEST_REVISION, edge(OnboardingStatus.IN_REVIEW, OnboardingStatus.IN_PROGRESS)),
            Map.entry(Transition.APPROVE, edge(OnboardingStatus.IN_REVIEW, OnboardingStatus.APPROVED)),
            Map.entry(Transition.REJECT, edge(OnboardingStatus.IN_REVIEW, OnboardingStatus.REJECTED)),
            Map.entry(Transition.RETRY_FAULT_RULES, edge(OnboardingStatus.IN_REVIEW, OnboardingStatus.EVALUATING)),
            Map.entry(Transition.EXPIRE, edge(OnboardingStatus.IN_PROGRESS, OnboardingStatus.REJECTED)));

    private static final Set<OnboardingStatus> OPEN =
            EnumSet.of(OnboardingStatus.IN_PROGRESS, OnboardingStatus.EVALUATING, OnboardingStatus.IN_REVIEW);
    private static final Set<OnboardingStatus> FINAL = EnumSet.of(OnboardingStatus.APPROVED, OnboardingStatus.REJECTED);

    private static final Map<Action, Set<OnboardingStatus>> ALLOWED = Map.of(
            Action.APPLICANT_COMMENT, EnumSet.of(OnboardingStatus.IN_PROGRESS),
            Action.NOTARY_COMMENT, EnumSet.of(OnboardingStatus.IN_REVIEW),
            Action.APPLICANT_DOCUMENT_CHANGE, EnumSet.of(OnboardingStatus.IN_PROGRESS),
            Action.NOTARY_REQUEST_DOCUMENT, EnumSet.of(OnboardingStatus.IN_REVIEW),
            Action.NOTARY_SET_IDENTITY_ATTRIBUTES, EnumSet.of(OnboardingStatus.IN_REVIEW),
            Action.NOTARY_SET_EXPIRATION, OPEN,
            Action.SET_CREDENTIAL_ID, EnumSet.of(OnboardingStatus.APPROVED),
            Action.APPLICANT_DELETE, OPEN,
            Action.NOTARY_DELETE, FINAL,
            Action.RETENTION_DELETE, EnumSet.of(OnboardingStatus.REJECTED));

    private RequestStateMachine() {}

    private static Edge edge(OnboardingStatus from, OnboardingStatus to) {
        return new Edge(from, to);
    }

    /**
     * Returns the target state of a transition, or empty when the transition is not allowed from the current state.
     *
     * @param current the current status
     * @param transition the requested transition
     * @return the new status when allowed
     */
    public static Optional<OnboardingStatus> target(OnboardingStatus current, Transition transition) {
        Edge edge = EDGES.get(transition);
        return edge.from() == current ? Optional.of(edge.to()) : Optional.empty();
    }

    /**
     * Tells whether a non-transition action is allowed in the current state.
     *
     * @param current the current status
     * @param action the action
     * @return true when allowed
     */
    public static boolean allows(OnboardingStatus current, Action action) {
        return ALLOWED.get(action).contains(current);
    }

    private record Edge(OnboardingStatus from, OnboardingStatus to) {}
}
