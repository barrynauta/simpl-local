package eu.simpl.onboarding.domain;

import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/** Participant type (D33): four fixed values with stable seeded ids and labels. */
public enum ParticipantType {
    CONSUMER("Consumer", "3a7d4c2e-5b1f-4e8a-9c3d-000000000001"),
    DATA_PROVIDER("Data Provider", "3a7d4c2e-5b1f-4e8a-9c3d-000000000002"),
    INFRASTRUCTURE_PROVIDER("Infrastructure Provider", "3a7d4c2e-5b1f-4e8a-9c3d-000000000003"),
    APPLICATION_PROVIDER("Application Provider", "3a7d4c2e-5b1f-4e8a-9c3d-000000000004");

    private final String label;
    private final UUID id;

    ParticipantType(String label, String id) {
        this.label = label;
        this.id = UUID.fromString(id);
    }

    public String label() {
        return label;
    }

    public UUID id() {
        return id;
    }

    public static Optional<ParticipantType> byId(UUID id) {
        return Arrays.stream(values()).filter(p -> p.id.equals(id)).findFirst();
    }
}
