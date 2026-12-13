package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.domain.Schema;

/**
 * A schema with the changelog of its latest version: the source of the schema metadata view.
 *
 * @param schema the schema
 * @param latestChangelog changelog of the latest version
 */
public record SchemaSummary(Schema schema, String latestChangelog) {}
