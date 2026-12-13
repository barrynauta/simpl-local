package eu.europa.ec.simpl.schemamanager.domain;

import java.time.Instant;
import java.util.Locale;

/**
 * A schema (CDM Schema): the versioned SHACL definition of one resource type or of federated search.
 * The status belongs to the schema (D11).
 *
 * @param name schema name
 * @param schemaType schema type
 * @param resourceType resource type as sent at creation, null for a federated search schema
 * @param title title, set at creation
 * @param description description, set at creation
 * @param status lifecycle status
 * @param latestVersion highest version number
 * @param latestChangelog changelog of the latest version
 * @param created creation time of the schema
 * @param modified last change time of the schema
 */
public record Schema(
        String name,
        SchemaType schemaType,
        String resourceType,
        String title,
        String description,
        SchemaStatus status,
        long latestVersion,
        String latestChangelog,
        Instant created,
        Instant modified) {

    public SchemaKey key() {
        return new SchemaKey(name, schemaType);
    }

    /**
     * The scope of the one-published rule: all federated search schemas, or all resource description
     * schemas of one resource type (case-insensitive).
     *
     * @return the scope identifier
     */
    public String scope() {
        return scopeOf(schemaType, resourceType);
    }

    /**
     * Computes the scope of the one-published rule.
     *
     * @param schemaType schema type
     * @param resourceType resource type, ignored for SEARCH
     * @return the scope identifier
     */
    public static String scopeOf(SchemaType schemaType, String resourceType) {
        if (schemaType == SchemaType.SEARCH) {
            return "SEARCH";
        }
        return "RESOURCE:" + (resourceType == null ? "" : resourceType.toLowerCase(Locale.ROOT));
    }
}
