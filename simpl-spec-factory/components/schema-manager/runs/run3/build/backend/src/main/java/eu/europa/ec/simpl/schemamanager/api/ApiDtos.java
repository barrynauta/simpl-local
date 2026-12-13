package eu.europa.ec.simpl.schemamanager.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.schemamanager.domain.PageResult;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;

/** Wire representations of the OpenAPI, with the OpenAPI names (D5, D30). */
final class ApiDtos {

    private ApiDtos() {}

    /** Item of GetAllSchemasResponsePayload.metadata. */
    record SchemaListItem(
            String name,
            String title,
            String description,
            @JsonInclude(JsonInclude.Include.NON_NULL) String resourceType,
            String schemaType,
            String version,
            String changelog,
            String status,
            String latestVersion,
            Instant created,
            Instant modified) {

        static SchemaListItem of(Schema schema) {
            String version = Long.toString(schema.latestVersion());
            return new SchemaListItem(
                    schema.name(),
                    schema.title(),
                    schema.description(),
                    schema.resourceType(),
                    schema.schemaType().name(),
                    version,
                    schema.latestChangelog(),
                    schema.status().name(),
                    version,
                    schema.created(),
                    schema.modified());
        }
    }

    /** SchemaVersionMetadata of common-components.yaml. */
    record VersionItem(
            String name, String graphName, String version, String changelog, Instant created, String schemaType) {

        static VersionItem of(SchemaVersion version) {
            return new VersionItem(
                    version.name(),
                    version.graphName(),
                    Long.toString(version.version()),
                    version.changelog(),
                    version.created(),
                    version.schemaType().name());
        }
    }

    /**
     * Paging wrapper of GetAllSchemasResponsePayload and GetSchemaVersionsResponsePayload.
     *
     * @param <T> item type
     */
    record Page<T>(int page, long totalPages, long total, int pageSize, String next, List<T> metadata) {

        static <S, T> Page<T> of(PageResult<S> result, Function<S, T> mapper, String next) {
            return new Page<>(
                    result.page(),
                    result.totalPages(),
                    result.total(),
                    result.pageSize(),
                    next,
                    result.items().stream().map(mapper).toList());
        }
    }

    /** CreateSchemaResponsePayload. */
    record CreateSchemaResponse(String schemaName, String schemaVersion, List<ValidationIssue> validationWarnings) {}

    /** CreateNewVersionSchemaResponsePayload. */
    record NewVersionResponse(
            String name,
            String description,
            String title,
            @JsonInclude(JsonInclude.Include.NON_NULL) String resourceType,
            String schemaType,
            String version,
            String changelog,
            String status,
            List<ValidationIssue> validationWarnings) {

        static NewVersionResponse of(Schema schema, List<ValidationIssue> warnings) {
            return new NewVersionResponse(
                    schema.name(),
                    schema.description(),
                    schema.title(),
                    schema.resourceType(),
                    schema.schemaType().name(),
                    Long.toString(schema.latestVersion()),
                    schema.latestChangelog(),
                    schema.status().name(),
                    warnings);
        }
    }

    /** SchemaCategory, the PATCH answer. */
    record SchemaCategory(
            String name,
            String title,
            String description,
            @JsonInclude(JsonInclude.Include.NON_NULL) String resourceType,
            String schemaType,
            String status,
            String latestVersion,
            Instant created,
            Instant modified) {

        static SchemaCategory of(Schema schema) {
            return new SchemaCategory(
                    schema.name(),
                    schema.title(),
                    schema.description(),
                    schema.resourceType(),
                    schema.schemaType().name(),
                    schema.status().name(),
                    Long.toString(schema.latestVersion()),
                    schema.created(),
                    schema.modified());
        }
    }

    /** Webhook. */
    record WebhookResponse(String webhookId, String targetUrl, List<String> events) {

        static WebhookResponse of(Webhook webhook) {
            return new WebhookResponse(
                    webhook.webhookId(),
                    webhook.targetUrl(),
                    webhook.events().stream().map(Enum::name).toList());
        }
    }
}
