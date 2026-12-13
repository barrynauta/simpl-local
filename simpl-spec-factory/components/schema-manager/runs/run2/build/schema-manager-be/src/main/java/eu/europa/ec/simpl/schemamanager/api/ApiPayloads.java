package eu.europa.ec.simpl.schemamanager.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.store.SchemaSummary;
import java.util.List;

/** The payloads of the OpenAPI, with its wire names (D5, D30). */
public final class ApiPayloads {

    private ApiPayloads() {}

    /**
     * CreateSchemaResponsePayload.
     *
     * @param schemaName schema name
     * @param schemaVersion version
     * @param validationWarnings warnings
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record CreateSchemaResponse(
            String schemaName, String schemaVersion, List<ValidationIssue> validationWarnings) {}

    /**
     * CreateNewVersionSchemaResponsePayload.
     *
     * @param name schema name
     * @param description description
     * @param title title
     * @param resourceType resource type, absent for SEARCH
     * @param schemaType schema type
     * @param version version
     * @param changelog changelog
     * @param status status of the schema after the call (D11)
     * @param validationWarnings warnings
     */
    public record CreateVersionResponse(
            String name,
            String description,
            String title,
            String resourceType,
            String schemaType,
            String version,
            String changelog,
            String status,
            List<ValidationIssue> validationWarnings) {

        static CreateVersionResponse of(Schema schema, SchemaVersion version, List<ValidationIssue> warnings) {
            return new CreateVersionResponse(
                    schema.name(),
                    schema.description(),
                    schema.title(),
                    schema.resourceType(),
                    schema.schemaType().name(),
                    version.versionString(),
                    version.changelog(),
                    schema.status().name(),
                    warnings);
        }
    }

    /**
     * SchemaCategory: the PATCH response.
     *
     * @param name schema name
     * @param title title
     * @param description description
     * @param resourceType resource type, absent for SEARCH
     * @param schemaType schema type
     * @param status status
     * @param latestVersion latest version
     * @param created creation time
     * @param modified last change time
     */
    public record SchemaCategory(
            String name,
            String title,
            String description,
            String resourceType,
            String schemaType,
            String status,
            String latestVersion,
            String created,
            String modified) {

        static SchemaCategory of(Schema schema) {
            return new SchemaCategory(
                    schema.name(),
                    schema.title(),
                    schema.description(),
                    schema.resourceType(),
                    schema.schemaType().name(),
                    schema.status().name(),
                    Long.toString(schema.latestVersion()),
                    schema.created().toString(),
                    schema.modified().toString());
        }
    }

    /**
     * An item of GetAllSchemasResponsePayload.metadata (schema metadata, D30).
     *
     * @param name schema name
     * @param title title
     * @param description description
     * @param resourceType resource type, absent for SEARCH
     * @param schemaType schema type
     * @param version latest version
     * @param changelog changelog of the latest version
     * @param status status of the schema
     * @param latestVersion latest version (extra field, as upstream)
     * @param created creation time (extra field)
     * @param modified last change time (extra field)
     */
    public record SchemaMetadata(
            String name,
            String title,
            String description,
            String resourceType,
            String schemaType,
            String version,
            String changelog,
            String status,
            String latestVersion,
            String created,
            String modified) {

        static SchemaMetadata of(SchemaSummary summary) {
            Schema schema = summary.schema();
            String version = Long.toString(schema.latestVersion());
            return new SchemaMetadata(
                    schema.name(),
                    schema.title(),
                    schema.description(),
                    schema.resourceType(),
                    schema.schemaType().name(),
                    version,
                    summary.latestChangelog(),
                    schema.status().name(),
                    version,
                    schema.created().toString(),
                    schema.modified().toString());
        }
    }

    /**
     * GetAllSchemasResponsePayload. next is null on the last page (D31).
     *
     * @param page page number
     * @param totalPages number of pages
     * @param total number of schemas
     * @param pageSize page size
     * @param next link to the next page, null on the last page
     * @param metadata the schemas
     */
    public record SchemaPage(
            long page,
            long totalPages,
            long total,
            long pageSize,
            @JsonInclude(JsonInclude.Include.ALWAYS) String next,
            List<SchemaMetadata> metadata) {}

    /**
     * SchemaVersionMetadata (common-components).
     *
     * @param name schema name
     * @param graphName named graph of the version
     * @param version version
     * @param changelog changelog
     * @param created creation time
     * @param schemaType schema type
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record SchemaVersionMetadata(
            String name, String graphName, String version, String changelog, String created, String schemaType) {

        static SchemaVersionMetadata of(SchemaVersion version) {
            return new SchemaVersionMetadata(
                    version.name(),
                    version.graphName(),
                    version.versionString(),
                    version.changelog(),
                    version.created().toString(),
                    version.schemaType().name());
        }
    }

    /**
     * GetSchemaVersionsResponsePayload (common-components).
     *
     * @param page page number
     * @param totalPages number of pages
     * @param total number of versions
     * @param pageSize page size
     * @param next link to the next page, null on the last page
     * @param metadata the versions
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record VersionPage(
            long page, long totalPages, long total, long pageSize, String next, List<SchemaVersionMetadata> metadata) {}

    /**
     * Webhook.
     *
     * @param webhookId id
     * @param targetUrl target URL
     * @param events event types
     */
    public record WebhookPayload(String webhookId, String targetUrl, List<String> events) {

        static WebhookPayload of(Webhook webhook) {
            return new WebhookPayload(
                    webhook.webhookId().toString(),
                    webhook.targetUrl(),
                    webhook.events().stream().map(SchemaEventType::wireName).toList());
        }
    }
}
