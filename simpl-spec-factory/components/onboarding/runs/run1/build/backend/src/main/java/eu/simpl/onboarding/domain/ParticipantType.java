package eu.simpl.onboarding.domain;

import java.util.Optional;
import java.util.UUID;

/** The fixed set of four participant types, one per request (decision D33). */
public enum ParticipantType {
    CONSUMER("Consumer", "5a2b7c00-0000-4000-8000-000000000001"),
    DATA_PROVIDER("Data Provider", "5a2b7c00-0000-4000-8000-000000000002"),
    INFRASTRUCTURE_PROVIDER("Infrastructure Provider", "5a2b7c00-0000-4000-8000-000000000003"),
    APPLICATION_PROVIDER("Application Provider", "5a2b7c00-0000-4000-8000-000000000004");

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

    public static Optional<ParticipantType> fromValue(String value) {
        for (ParticipantType type : values()) {
            if (type.name().equals(value)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    public static Optional<ParticipantType> fromId(UUID id) {
        for (ParticipantType type : values()) {
            if (type.id.equals(id)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
