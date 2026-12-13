package eu.europa.ec.simpl.schemamanager.domain;

import java.util.Optional;

/** Status of a schema (glossary, state table 'Schema status'). */
public enum SchemaStatus {
    PUBLISHED,
    REVOKED;

    /**
     * Parses a wire value, case-sensitive as the OpenAPI enum.
     *
     * @param value the value as sent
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
