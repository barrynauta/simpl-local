package eu.europa.ec.simpl.offboarding.domain;

/**
 * The outcome of one check. PASSED: nothing active found. FAILED: something active found.
 * NOT_POSSIBLE: the check could not be performed; counts as failed. NOT_APPLICABLE: the check does
 * not apply to the participant.
 */
public enum CheckOutcome {
    PASSED,
    FAILED,
    NOT_POSSIBLE,
    NOT_APPLICABLE
}
