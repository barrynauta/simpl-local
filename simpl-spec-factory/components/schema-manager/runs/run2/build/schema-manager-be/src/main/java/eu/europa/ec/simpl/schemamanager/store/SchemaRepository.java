package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaScope;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import java.util.Optional;
import org.apache.jena.rdf.model.Model;

/** Store access for schemas and their versions. Every method may throw {@link StoreException}. */
public interface SchemaRepository {

    /**
     * @param key schema key
     * @return the schema, or empty
     */
    Optional<Schema> find(SchemaKey key);

    /**
     * @param scope scope of the one-published rule
     * @param excluding a schema to leave out, may be null
     * @return whether a schema of the scope other than the excluded one is PUBLISHED
     */
    boolean isPublishedInScope(SchemaScope scope, SchemaKey excluding);

    /**
     * @param filter the filter
     * @param offset number of items to skip
     * @param limit maximum number of items
     * @return a page of schemas ordered by name
     */
    ResultPage<SchemaSummary> list(SchemaFilter filter, long offset, int limit);

    /**
     * @param key schema key
     * @param offset number of items to skip
     * @param limit maximum number of items
     * @return a page of versions ordered by the version subject URI as text (D31)
     */
    ResultPage<SchemaVersion> listVersions(SchemaKey key, long offset, int limit);

    /**
     * @param key schema key
     * @param version the version as given in the path
     * @return the version, or empty
     */
    Optional<SchemaVersion> findVersion(SchemaKey key, String version);

    /**
     * @param version a stored version
     * @return the schema definition of the version, with its prefixes
     */
    Model loadDefinition(SchemaVersion version);

    /**
     * Stores a new schema and its first version in one atomic step.
     *
     * @param schema the schema
     * @param version its first version
     * @param definition the schema definition
     */
    void create(Schema schema, SchemaVersion version, Model definition);

    /**
     * Stores a new version and the new state of its schema in one atomic step.
     *
     * @param schema the schema after the new version
     * @param version the new version
     * @param definition the schema definition
     */
    void addVersion(Schema schema, SchemaVersion version, Model definition);

    /**
     * Stores a new status of a schema.
     *
     * @param schema the schema with its new status
     */
    void updateStatus(Schema schema);

    /** @return whether the store answers */
    boolean isAvailable();

    /**
     * @param key schema key
     * @param version version number
     * @return the name of the named graph that holds the schema definition of the version
     */
    String graphName(SchemaKey key, long version);
}
