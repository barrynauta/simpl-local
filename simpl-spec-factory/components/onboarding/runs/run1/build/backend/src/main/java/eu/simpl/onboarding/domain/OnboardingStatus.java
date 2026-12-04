package eu.simpl.onboarding.domain;

import java.util.UUID;

/** The five states of an onboarding request (decision D7) with their fixed labels (decision D28). */
public enum OnboardingStatus {
    IN_PROGRESS("In progress", "6f0c1e10-0000-4000-8000-000000000001"),
    EVALUATING("Evaluating", "6f0c1e10-0000-4000-8000-000000000002"),
    IN_REVIEW("In review", "6f0c1e10-0000-4000-8000-000000000003"),
    APPROVED("Approved", "6f0c1e10-0000-4000-8000-000000000004"),
    REJECTED("Rejected", "6f0c1e10-0000-4000-8000-000000000005");

    private final String label;
    private final UUID id;

    OnboardingStatus(String label, String id) {
        this.label = label;
        this.id = UUID.fromString(id);
    }

    public String label() {
        return label;
    }

    public UUID id() {
        return id;
    }

    /** APPROVED and REJECTED are final: no further status change is possible. */
    public boolean isFinal() {
        return this == APPROVED || this == REJECTED;
    }
}
