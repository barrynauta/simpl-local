package eu.europa.ec.simpl.schemamanager.domain;

/**
 * The schema lifecycle of D13 as pure functions: which status a write leads to. The store applies
 * the same rules inside one atomic update (D54); these functions are the single definition the
 * service and the tests share.
 */
public final class SchemaLifecycle {

    public static final String SEARCH_PUBLISHED_CONFLICT = "There exists already another published search schema.";
    public static final String ALREADY_REVOKED = "Schema is already in status REVOKED";

    private SchemaLifecycle() {}

    /**
     * Status of a new schema (D7, D8).
     *
     * @param schemaType schema type of the new schema
     * @param publishedInScope whether another schema of the scope is PUBLISHED
     * @return the status of the new schema
     * @throws ProblemException 409 for a federated search schema when one is already PUBLISHED
     */
    public static SchemaStatus statusOnCreate(SchemaType schemaType, boolean publishedInScope) {
        if (!publishedInScope) {
            return SchemaStatus.PUBLISHED;
        }
        if (schemaType == SchemaType.SEARCH) {
            throw ProblemException.conflict(SEARCH_PUBLISHED_CONFLICT);
        }
        return SchemaStatus.REVOKED;
    }

    /**
     * Status of a schema after a new version (D11, D12).
     *
     * @param current current status of the schema
     * @param schemaType schema type
     * @param otherPublishedInScope whether another schema of the scope is PUBLISHED
     * @return status after the new version
     * @throws ProblemException 409 for a revoked federated search schema when another one is PUBLISHED
     */
    public static SchemaStatus statusOnNewVersion(
            SchemaStatus current, SchemaType schemaType, boolean otherPublishedInScope) {
        if (current == SchemaStatus.PUBLISHED || !otherPublishedInScope) {
            return SchemaStatus.PUBLISHED;
        }
        if (schemaType == SchemaType.SEARCH) {
            throw ProblemException.conflict(SEARCH_PUBLISHED_CONFLICT);
        }
        return SchemaStatus.REVOKED;
    }

    /**
     * Checks that a revoke may be done (D9, D10).
     *
     * @param current current status
     * @throws ProblemException 409 when the schema is already REVOKED
     */
    public static void checkRevoke(SchemaStatus current) {
        if (current == SchemaStatus.REVOKED) {
            throw ProblemException.conflict(ALREADY_REVOKED);
        }
    }
}
