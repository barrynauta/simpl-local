package eu.simpl.onboarding.domain;

import static eu.simpl.onboarding.domain.Enums.RequestStatus.APPROVED;
import static eu.simpl.onboarding.domain.Enums.RequestStatus.EVALUATING;
import static eu.simpl.onboarding.domain.Enums.RequestStatus.IN_PROGRESS;
import static eu.simpl.onboarding.domain.Enums.RequestStatus.IN_REVIEW;
import static eu.simpl.onboarding.domain.Enums.RequestStatus.REJECTED;

import eu.simpl.onboarding.domain.Enums.RequestStatus;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The onboarding request state machine of D7 and the per-status action windows of D10, D12, D13, D17, D18
 * (glossary 'Request transitions' and 'Actions allowed per status'). Pure; no I/O.
 */
public final class StateMachine {

    /** Every action the API or a job can take on a request. */
    public enum Action {
        SUBMIT, EVALUATION_END, REQUEST_REVISION, APPROVE, AUTO_APPROVE, REJECT, EVALUATE_FAULT_RULES, STUCK_JOB,
        EXPIRE, APPLICANT_DELETE, NOTARY_DELETE, APPLICANT_COMMENT, NOTARY_COMMENT, UPLOAD_DOCUMENT,
        DELETE_DOCUMENT, FETCH_EIDAS, REQUEST_ADDITIONAL_DOCUMENT, REPLACE_IDENTITY_ATTRIBUTES,
        SET_EXPIRATION, SET_CREDENTIAL
    }

    private static final Map<Action, Set<RequestStatus>> ALLOWED_FROM = Map.ofEntries(
            Map.entry(Action.SUBMIT, EnumSet.of(IN_PROGRESS)),
            Map.entry(Action.EVALUATION_END, EnumSet.of(EVALUATING)),
            Map.entry(Action.REQUEST_REVISION, EnumSet.of(IN_REVIEW)),
            Map.entry(Action.APPROVE, EnumSet.of(IN_REVIEW)),
            Map.entry(Action.AUTO_APPROVE, EnumSet.of(EVALUATING)),
            Map.entry(Action.REJECT, EnumSet.of(IN_REVIEW)),
            Map.entry(Action.EVALUATE_FAULT_RULES, EnumSet.of(IN_REVIEW)),
            Map.entry(Action.STUCK_JOB, EnumSet.of(EVALUATING)),
            Map.entry(Action.EXPIRE, EnumSet.of(IN_PROGRESS)),
            Map.entry(Action.APPLICANT_DELETE, EnumSet.of(IN_PROGRESS, EVALUATING, IN_REVIEW)),
            Map.entry(Action.NOTARY_DELETE, EnumSet.of(APPROVED, REJECTED)),
            Map.entry(Action.APPLICANT_COMMENT, EnumSet.of(IN_PROGRESS)),
            Map.entry(Action.NOTARY_COMMENT, EnumSet.of(IN_REVIEW)),
            Map.entry(Action.UPLOAD_DOCUMENT, EnumSet.of(IN_PROGRESS)),
            Map.entry(Action.DELETE_DOCUMENT, EnumSet.of(IN_PROGRESS)),
            Map.entry(Action.FETCH_EIDAS, EnumSet.of(IN_PROGRESS)),
            Map.entry(Action.REQUEST_ADDITIONAL_DOCUMENT, EnumSet.of(IN_REVIEW)),
            Map.entry(Action.REPLACE_IDENTITY_ATTRIBUTES, EnumSet.of(IN_REVIEW)),
            Map.entry(Action.SET_EXPIRATION, EnumSet.of(IN_PROGRESS, EVALUATING, IN_REVIEW)),
            Map.entry(Action.SET_CREDENTIAL, EnumSet.of(APPROVED)));

    private StateMachine() {
    }

    public static boolean allowed(Action action, RequestStatus from) {
        return ALLOWED_FROM.get(action).contains(from);
    }

    /** The target status of a transition with a fixed target (D7). */
    public static RequestStatus target(Action action) {
        return switch (action) {
            case REQUEST_REVISION -> IN_PROGRESS;
            case APPROVE, AUTO_APPROVE -> APPROVED;
            case REJECT, EXPIRE -> REJECTED;
            case EVALUATE_FAULT_RULES -> EVALUATING;
            case STUCK_JOB -> IN_REVIEW;
            default -> throw new IllegalArgumentException("no fixed target for " + action);
        };
    }

    /** Submit goes to EVALUATING when a rule execution must run, else to IN_REVIEW (D7, D8). */
    public static RequestStatus submitTarget(boolean someExecutionMustRun) {
        return someExecutionMustRun ? EVALUATING : IN_REVIEW;
    }
}
