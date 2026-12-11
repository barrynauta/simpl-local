package eu.europa.ec.simpl.onboarding.domain;

/** The five states of an onboarding request (D7) with their fixed labels (D28). */
public enum RequestStatus {
    IN_PROGRESS("IN PROGRESS"),
    EVALUATING("EVALUATING"),
    IN_REVIEW("IN REVIEW"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    private final String defaultLabel;

    RequestStatus(String defaultLabel) {
        this.defaultLabel = defaultLabel;
    }

    public String defaultLabel() {
        return defaultLabel;
    }

    public boolean isFinal() {
        return this == APPROVED || this == REJECTED;
    }
}
