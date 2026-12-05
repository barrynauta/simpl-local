package eu.simpl.onboarding.domain;

import java.util.UUID;

/** Onboarding request status (D7, D28): fixed values, fixed labels and stable ids. */
public enum RequestStatus {
    IN_PROGRESS("In progress", "6f1c0b52-1a3e-4c55-9d0e-000000000001"),
    EVALUATING("Evaluating", "6f1c0b52-1a3e-4c55-9d0e-000000000002"),
    IN_REVIEW("In review", "6f1c0b52-1a3e-4c55-9d0e-000000000003"),
    APPROVED("Approved", "6f1c0b52-1a3e-4c55-9d0e-000000000004"),
    REJECTED("Rejected", "6f1c0b52-1a3e-4c55-9d0e-000000000005");

    private final String label;
    private final UUID id;

    RequestStatus(String label, String id) {
        this.label = label;
        this.id = UUID.fromString(id);
    }

    public String label() {
        return label;
    }

    public UUID id() {
        return id;
    }

    public boolean isFinal() {
        return this == APPROVED || this == REJECTED;
    }
}
