package eu.europa.ec.simpl.domebridge.domain;

import java.util.List;

/** A DOME schema as the Schema Manager holds it: which fields DOME takes, by name and JSON type. */
public record DomeSchema(DomeSchemaType type, String version, List<Field> fields) {

    /** One field of the schema. */
    public record Field(String name, String type) {}

    public boolean hasField(String name) {
        return fields.stream().anyMatch(field -> field.name().equals(name));
    }
}
