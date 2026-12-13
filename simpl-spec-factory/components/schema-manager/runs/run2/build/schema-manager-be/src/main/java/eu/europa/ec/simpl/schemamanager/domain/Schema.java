package eu.europa.ec.simpl.schemamanager.domain;

import java.time.Instant;

/**
 * The schema aggregate (CDM Schema): identity, metadata set at creation, status and a pointer to
 * the latest version.
 *
 * @param name schema name
 * @param schemaType schema type
 * @param resourceType resource type as sent; null for a federated search schema
 * @param title title, never changes
 * @param description description, never changes
 * @param status status of the schema
 * @param latestVersion highest version number
 * @param created creation time
 * @param modified last change time
 */
public record Schema(
        String name,
        SchemaType schemaType,
        String resourceType,
        String title,
        String description,
        SchemaStatus status,
        long latestVersion,
        Instant created,
        Instant modified) {

    /** @return the identity key of this schema */
    public SchemaKey key() {
        return new SchemaKey(name, schemaType);
    }

    /** @return the scope of the one-published rule this schema belongs to */
    public SchemaScope scope() {
        return SchemaScope.of(schemaType, resourceType);
    }

    /**
     * @param newStatus status to set
     * @param at time of the change
     * @return a copy with the new status
     */
    public Schema withStatus(SchemaStatus newStatus, Instant at) {
        return new Schema(name, schemaType, resourceType, title, description, newStatus, latestVersion, created, at);
    }

    /**
     * @param version new latest version
     * @param newStatus status after the new version
     * @param at time of the change
     * @return a copy pointing to the new latest version
     */
    public Schema withNewVersion(long version, SchemaStatus newStatus, Instant at) {
        return new Schema(name, schemaType, resourceType, title, description, newStatus, version, created, at);
    }
}
