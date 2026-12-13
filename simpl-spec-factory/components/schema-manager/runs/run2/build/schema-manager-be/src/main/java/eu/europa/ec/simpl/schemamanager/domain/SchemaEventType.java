package eu.europa.ec.simpl.schemamanager.domain;

import java.util.Optional;

/** Schema event types (glossary, state table 'Schema event type'). */
public enum SchemaEventType {
    SCHEMA_PUBLISHED("SchemaPublished"),
    SCHEMA_REVOKED("SchemaRevoked");

    private final String wireName;

    SchemaEventType(String wireName) {
        this.wireName = wireName;
    }

    /** @return the name on the wire, for example SchemaPublished */
    public String wireName() {
        return wireName;
    }

    /**
     * The event that a schema status after a write raises (D24).
     *
     * @param status the schema status after the write
     * @return SchemaPublished for PUBLISHED, SchemaRevoked for REVOKED
     */
    public static SchemaEventType forStatus(SchemaStatus status) {
        return status == SchemaStatus.PUBLISHED ? SCHEMA_PUBLISHED : SCHEMA_REVOKED;
    }

    /**
     * Parses a wire name, case-sensitive.
     *
     * @param wireName the wire name
     * @return the event type, or empty when unknown
     */
    public static Optional<SchemaEventType> fromWireName(String wireName) {
        for (SchemaEventType type : values()) {
            if (type.wireName.equals(wireName)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /** @return the comma separated list of valid wire names */
    public static String validWireNames() {
        return SCHEMA_PUBLISHED.wireName + ", " + SCHEMA_REVOKED.wireName;
    }
}
