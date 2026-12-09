package eu.simpl.onboarding.domain;

/** Onboarding request states (D7). APPROVED and REJECTED are final. */
public enum RequestStatus {
    IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED;

    public boolean isFinal() {
        return this == APPROVED || this == REJECTED;
    }
}
