package eu.europa.ec.simpl.schemamanager.domain;

import java.util.Optional;

/** Schema event types (glossary, schema event type table). */
public enum SchemaEventType {
    SchemaPublished,
    SchemaRevoked;

    /**
     * Parses a wire value, case-sensitive.
     *
     * @param value the raw value
     * @return the event type, or empty
     */
    public static Optional<SchemaEventType> parse(String value) {
        for (SchemaEventType type : values()) {
            if (type.name().equals(value)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /**
     * The event raised for a schema status after a write (D24).
     *
     * @param status status of the schema after the write
     * @return the event type
     */
    public static SchemaEventType forStatus(SchemaStatus status) {
        return status == SchemaStatus.PUBLISHED ? SchemaPublished : SchemaRevoked;
    }
}
