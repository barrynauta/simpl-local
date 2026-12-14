package eu.europa.ec.simpl.offboarding.domain;

/**
 * The result of a recorded off-boarding attempt (AD-10, OB-R13).
 */
public enum OffboardingResult {
    COMPLETED,
    FORCED,
    STOPPED,
    INTERRUPTED
}
