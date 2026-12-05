package eu.simpl.onboarding.domain;

/** Actions on an onboarding request that change its status (glossary, request transitions). */
public enum RequestAction {
    SUBMIT_TO_EVALUATION,
    SUBMIT_TO_REVIEW,
    RETURN_FOR_CORRECTION,
    EVALUATION_TO_REVIEW,
    AUTOMATIC_APPROVAL,
    STUCK_EVALUATION,
    REQUEST_REVISION,
    RETRY_FAULT_RULES,
    APPROVE,
    REJECT,
    EXPIRE
}
