package eu.europa.ec.simpl.schemamanager.domain;

import java.time.Instant;

/**
 * One immutable version of a schema (CDM SchemaVersion). It has no stored status (D11).
 *
 * @param name schema name
 * @param schemaType schema type
 * @param version version number
 * @param changelog changelog of the version
 * @param created creation time
 * @param graphName name of the named graph that holds the schema definition
 */
public record SchemaVersion(
        String name, SchemaType schemaType, long version, String changelog, Instant created, String graphName) {

    /** @return the version as the wire string, for example "1" */
    public String versionString() {
        return Long.toString(version);
    }
}
