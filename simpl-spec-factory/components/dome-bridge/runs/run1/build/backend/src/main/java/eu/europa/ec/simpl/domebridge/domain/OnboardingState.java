package eu.europa.ec.simpl.domebridge.domain;

/** States of the onboarding of the data space into DOME (section 3.2). */
public enum OnboardingState {
    REQUESTED,
    CLARIFICATION_REQUESTED,
    WITHDRAWN,
    APPROVED,
    REJECTED,
    CONNECTED,
    DEACTIVATING,
    DEACTIVATED
}
