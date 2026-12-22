package eu.europa.ec.simpl.domebridge.domain;

/** The decision DOME took in its portal, as the Federation Manager records it (DOME-R13). */
public record OnboardingDecision(Verdict decision, String domeReference, String note) {

    /** What DOME decided. */
    public enum Verdict {
        APPROVED(OnboardingState.APPROVED),
        REJECTED(OnboardingState.REJECTED),
        CLARIFICATION_REQUESTED(OnboardingState.CLARIFICATION_REQUESTED);

        private final OnboardingState leadsTo;

        Verdict(OnboardingState leadsTo) {
            this.leadsTo = leadsTo;
        }

        OnboardingState leadsTo() {
            return leadsTo;
        }
    }
}
