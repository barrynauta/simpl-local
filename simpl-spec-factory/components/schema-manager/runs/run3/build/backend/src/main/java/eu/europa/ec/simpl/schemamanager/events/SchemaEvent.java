package eu.europa.ec.simpl.schemamanager.events;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;

/**
 * The schema event payload of D24: {eventId, eventType, timestamp, data: {schema, version}}.
 *
 * @param eventId UUID of the event
 * @param eventType SchemaPublished or SchemaRevoked
 * @param timestamp ISO 8601 UTC time of the change
 * @param data the schema and the version
 */
public record SchemaEvent(String eventId, SchemaEventType eventType, String timestamp, Data data) {

    /**
     * Event data.
     *
     * @param schema the schema
     * @param version the version concerned
     */
    public record Data(SchemaData schema, VersionData version) {}

    /**
     * Schema part of the payload.
     *
     * @param name schema name
     * @param uri schema URI
     * @param title title
     * @param description description
     * @param resourceType resource type, absent for SEARCH
     * @param schemaType schema type
     * @param status status after the change
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SchemaData(
            String name,
            String uri,
            String title,
            String description,
            String resourceType,
            String schemaType,
            String status) {}

    /**
     * Version part of the payload.
     *
     * @param uri version URI
     * @param version version
     * @param changelog changelog
     * @param created creation time of the version
     */
    public record VersionData(String uri, String version, String changelog, String created) {}
}
