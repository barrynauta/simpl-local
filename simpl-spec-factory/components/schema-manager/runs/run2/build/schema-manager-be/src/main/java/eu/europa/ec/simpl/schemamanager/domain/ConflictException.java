package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;

/** A write that conflicts with the stored state: 409 Conflict. */
public class ConflictException extends SchemaManagerException {

    /** Detail of the one-published rule for federated search schemas (D8, D12). */
    public static final String PUBLISHED_SEARCH_EXISTS = "There exists already another published search schema.";

    /** Detail of a revoke of a revoked schema (D10). */
    public static final String ALREADY_REVOKED = "Schema is already in status REVOKED";

    /** @param detail detail text */
    public ConflictException(String detail) {
        super(detail, List.of());
    }

    /**
     * @param name schema name
     * @return the conflict of an existing schema key (common-components example)
     */
    public static ConflictException sameName(String name) {
        return new ConflictException("Schema with name '" + name + "' already exists");
    }

    /** @return the conflict of a published federated search schema */
    public static ConflictException publishedSearchExists() {
        return new ConflictException(PUBLISHED_SEARCH_EXISTS);
    }

    /**
     * @param version the version that another request created first
     * @return the conflict of two concurrent new versions (D54)
     */
    public static ConflictException versionExists(long version) {
        return new ConflictException("Schema with version '" + version + "' already exists.");
    }
}
