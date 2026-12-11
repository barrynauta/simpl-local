package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;

/**
 * Filter of the schema list (GET /schemas), combined with AND.
 *
 * @param schemaType schema type, never null
 * @param status status, null for any
 * @param resourceTypeKey lower-case resource type, null for any
 */
public record SchemaFilter(SchemaType schemaType, SchemaStatus status, String resourceTypeKey) {}
