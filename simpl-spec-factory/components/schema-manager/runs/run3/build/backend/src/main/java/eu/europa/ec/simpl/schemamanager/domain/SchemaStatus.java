package eu.europa.ec.simpl.schemamanager.domain;

import java.util.Optional;

/** Lifecycle status of a schema (glossary, schema status table). */
public enum SchemaStatus {
    PUBLISHED,
    REVOKED;

    /**
     * Parses a wire value.
     *
     * @param value the raw value
     * @return the status, or empty when unknown
     */
    public static Optional<SchemaStatus> parse(String value) {
        for (SchemaStatus status : values()) {
            if (status.name().equals(value)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
