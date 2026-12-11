package eu.europa.ec.simpl.schemamanager.domain;

/**
 * Scope of the one-published rule (glossary): RESOURCE plus one resource type, or SEARCH.
 *
 * @param schemaType schema type
 * @param resourceTypeKey lower-case resource type for RESOURCE, null for SEARCH
 */
public record SchemaScope(SchemaType schemaType, String resourceTypeKey) {

    /**
     * @param schemaType schema type
     * @param resourceType resource type value as stored, ignored for SEARCH
     * @return the scope
     */
    public static SchemaScope of(SchemaType schemaType, String resourceType) {
        return schemaType == SchemaType.SEARCH
                ? new SchemaScope(SchemaType.SEARCH, null)
                : new SchemaScope(SchemaType.RESOURCE, ResourceType.scopeKey(resourceType));
    }
}
