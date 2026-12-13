package eu.europa.ec.simpl.schemamanager.domain;

import java.util.Optional;

/** Schema type: resource description schema (RESOURCE) or federated search schema (SEARCH). */
public enum SchemaType {
    RESOURCE,
    SEARCH;

    /**
     * Parses a wire value; an absent value means RESOURCE (D4).
     *
     * @param value the raw value, may be null
     * @return the schema type, or empty when the value is not a known schema type
     */
    public static Optional<SchemaType> parseOrDefault(String value) {
        if (value == null) {
            return Optional.of(RESOURCE);
        }
        for (SchemaType type : values()) {
            if (type.name().equals(value)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
