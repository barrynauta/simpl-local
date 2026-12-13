package eu.europa.ec.simpl.schemamanager.domain;

/**
 * The schema lifecycle of glossary.md 'Schema lifecycle' as amended by D7 to D12 (D13). It is the
 * only place where the status of a schema is decided.
 */
public final class SchemaLifecycle {

    private SchemaLifecycle() {}

    /**
     * Status of a new schema (D7, D8).
     *
     * @param schemaType type of the new schema
     * @param publishedInScope whether a schema of the same scope is PUBLISHED
     * @return PUBLISHED, or REVOKED for a resource description schema whose scope has a published one
     * @throws ConflictException for a federated search schema when one is PUBLISHED
     */
    public static SchemaStatus statusOfNewSchema(SchemaType schemaType, boolean publishedInScope) {
        if (!publishedInScope) {
            return SchemaStatus.PUBLISHED;
        }
        if (schemaType == SchemaType.SEARCH) {
            throw ConflictException.publishedSearchExists();
        }
        return SchemaStatus.REVOKED;
    }

    /**
     * Status of a schema after a new version (D11, D12).
     *
     * @param schema the schema before the new version
     * @param otherPublishedInScope whether another schema of its scope is PUBLISHED
     * @return the status after the new version
     * @throws ConflictException for a revoked federated search schema when another one is PUBLISHED
     */
    public static SchemaStatus statusAfterNewVersion(Schema schema, boolean otherPublishedInScope) {
        if (schema.status() == SchemaStatus.PUBLISHED || !otherPublishedInScope) {
            return SchemaStatus.PUBLISHED;
        }
        if (schema.schemaType() == SchemaType.SEARCH) {
            throw ConflictException.publishedSearchExists();
        }
        return SchemaStatus.REVOKED;
    }

    /**
     * Checks that a schema can be revoked (D9, D10).
     *
     * @param schema the schema
     * @throws ConflictException when the schema is already REVOKED
     */
    public static void checkRevocable(Schema schema) {
        if (schema.status() == SchemaStatus.REVOKED) {
            throw new ConflictException(ConflictException.ALREADY_REVOKED);
        }
    }
}
