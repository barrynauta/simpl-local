package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.domain.PageResult;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import java.time.Instant;
import java.util.Optional;
import org.apache.jena.rdf.model.Model;

/**
 * Persistence of schemas and their versions. Every write is one atomic conditional update in the
 * store (D54). Every store failure surfaces as {@link
 * eu.europa.ec.simpl.schemamanager.domain.StoreUnavailableException}.
 */
public interface SchemaRepository {

    /**
     * Finds a schema by its key.
     *
     * @param key the schema key
     * @return the schema or empty
     */
    Optional<Schema> find(SchemaKey key);

    /**
     * Whether a schema of the scope other than the given one is PUBLISHED.
     *
     * @param scope scope of the one-published rule
     * @param exclude schema to ignore, may be null
     * @return true when another schema of the scope is PUBLISHED
     */
    boolean isPublishedInScope(String scope, SchemaKey exclude);

    /**
     * Lists schemas of one type, ordered by name.
     *
     * @param schemaType schema type
     * @param status status filter or null
     * @param resourceType resource type filter (case-insensitive) or null
     * @param page page from 1
     * @param pageSize page size
     * @return the page
     */
    PageResult<Schema> list(SchemaType schemaType, SchemaStatus status, String resourceType, int page, int pageSize);

    /**
     * Lists the versions of a schema, ordered by version URI as text (D31).
     *
     * @param key the schema key
     * @param page page from 1
     * @param pageSize page size
     * @return the page
     */
    PageResult<SchemaVersion> listVersions(SchemaKey key, int page, int pageSize);

    /**
     * Finds one version of a schema, looked up as given (D48).
     *
     * @param key the schema key
     * @param version the version as given
     * @return the version or empty
     */
    Optional<SchemaVersion> findVersion(SchemaKey key, String version);

    /**
     * Reads the schema definition of a version.
     *
     * @param version the version
     * @return the graph with its stored prefixes
     */
    Model content(SchemaVersion version);

    /**
     * Stores a new schema with version 1. The status is decided inside the atomic step (D7, D8, D54).
     *
     * @param schema the new schema; its status and version are ignored
     * @param changelog changelog of version 1
     * @param content the schema definition
     * @param now creation time
     * @return the stored schema with its status
     * @throws eu.europa.ec.simpl.schemamanager.domain.ProblemException 409 when the key exists or, for
     *     SEARCH, another federated search schema is PUBLISHED
     */
    Schema create(Schema schema, String changelog, Model content, Instant now);

    /**
     * Stores the next version of a schema when its latest version is still the expected one (D12, D54).
     *
     * @param schema the schema as read before
     * @param nextVersion the next version number
     * @param changelog changelog
     * @param content the schema definition
     * @param now creation time
     * @return the schema after the write
     * @throws eu.europa.ec.simpl.schemamanager.domain.ProblemException 409 when another request stored
     *     this version first, or for SEARCH when another federated search schema is PUBLISHED
     */
    Schema addVersion(Schema schema, long nextVersion, String changelog, Model content, Instant now);

    /**
     * Changes a PUBLISHED schema to REVOKED.
     *
     * @param key the schema key
     * @param now change time
     * @return the schema after the change
     * @throws eu.europa.ec.simpl.schemamanager.domain.ProblemException 404 when absent, 409 when already
     *     REVOKED
     */
    Schema revoke(SchemaKey key, Instant now);
}
