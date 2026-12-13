package eu.europa.ec.simpl.schemamanager.events;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import java.time.Instant;
import java.util.UUID;

/**
 * The schema event body POSTed to subscribers (D24).
 *
 * @param eventId unique id of the event, the same on every attempt
 * @param eventType SchemaPublished or SchemaRevoked
 * @param timestamp time of the event, ISO 8601 UTC
 * @param data the schema and the version
 */
public record SchemaEvent(String eventId, String eventType, String timestamp, Data data) {

    /**
     * @param type event type
     * @param schema the schema after the change
     * @param version the latest version
     * @param schemaUri URI of the schema
     * @param versionUri URI of the version
     * @param at time of the event
     * @return the event
     */
    public static SchemaEvent of(
            SchemaEventType type,
            Schema schema,
            SchemaVersion version,
            String schemaUri,
            String versionUri,
            Instant at) {
        SchemaPart schemaPart = new SchemaPart(
                schema.name(),
                schemaUri,
                schema.title(),
                schema.description(),
                schema.resourceType(),
                schema.schemaType().name(),
                schema.status().name());
        VersionPart versionPart = new VersionPart(
                versionUri,
                version.versionString(),
                version.changelog(),
                version.created().toString());
        return new SchemaEvent(
                UUID.randomUUID().toString(), type.wireName(), at.toString(), new Data(schemaPart, versionPart));
    }

    /**
     * @param schema schema part
     * @param version version part
     */
    public record Data(SchemaPart schema, VersionPart version) {}

    /**
     * @param name schema name
     * @param uri schema URI
     * @param title title
     * @param description description
     * @param resourceType resource type, null for SEARCH
     * @param schemaType schema type
     * @param status status after the change
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record SchemaPart(
            String name,
            String uri,
            String title,
            String description,
            String resourceType,
            String schemaType,
            String status) {}

    /**
     * @param uri version URI
     * @param version version
     * @param changelog changelog
     * @param created creation time
     */
    public record VersionPart(String uri, String version, String changelog, String created) {}
}
