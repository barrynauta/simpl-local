package eu.europa.ec.simpl.schemamanager.domain;

/**
 * Schema key (D4): the schema name and the schema type. The resource type belongs to the schema
 * but is not needed to address it, as each name belongs to one resource type.
 *
 * @param name schema name
 * @param schemaType schema type
 */
public record SchemaKey(String name, SchemaType schemaType) {}
