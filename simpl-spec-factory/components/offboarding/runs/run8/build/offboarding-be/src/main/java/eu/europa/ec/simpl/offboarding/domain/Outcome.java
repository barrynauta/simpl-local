package eu.europa.ec.simpl.offboarding.domain;

/** Outcome of one check. */
public enum Outcome {
    PASSED,
    FAILED,
    NOT_POSSIBLE,
    NOT_APPLICABLE;

    /** PASSED and NOT_APPLICABLE let an ordinary off-boarding go on. */
    public boolean letsOffboardingGoOn() {
        return this == PASSED || this == NOT_APPLICABLE;
    }
}
