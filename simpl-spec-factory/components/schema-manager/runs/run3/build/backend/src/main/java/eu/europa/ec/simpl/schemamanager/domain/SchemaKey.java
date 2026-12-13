package eu.europa.ec.simpl.schemamanager.domain;

import java.util.Objects;

/**
 * The identity of a schema: schema name and schema type (D4). The resource type is an attribute of
 * a resource description schema, not part of the lookup.
 *
 * @param name the schema name
 * @param schemaType the schema type
 */
public record SchemaKey(String name, SchemaType schemaType) {

    public SchemaKey {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(schemaType, "schemaType");
    }
}
