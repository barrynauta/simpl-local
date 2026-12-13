package eu.europa.ec.simpl.schemamanager.domain;

import java.time.Instant;

/**
 * One immutable version of a schema (CDM SchemaVersion), without its schema definition.
 *
 * @param name schema name
 * @param schemaType schema type
 * @param version version number
 * @param changelog changelog of the version
 * @param created creation time of the version
 * @param graphName named graph that holds the schema definition
 */
public record SchemaVersion(
        String name, SchemaType schemaType, long version, String changelog, Instant created, String graphName) {}
