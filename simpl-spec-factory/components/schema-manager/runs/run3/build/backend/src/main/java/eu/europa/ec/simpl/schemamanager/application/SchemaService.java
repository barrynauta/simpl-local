package eu.europa.ec.simpl.schemamanager.application;

import eu.europa.ec.simpl.Versioning;
import eu.europa.ec.simpl.schemamanager.domain.PageResult;
import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaLifecycle;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import eu.europa.ec.simpl.schemamanager.events.SchemaEvent;
import eu.europa.ec.simpl.schemamanager.events.SchemaEventPublisher;
import eu.europa.ec.simpl.schemamanager.notification.ProviderNotifier;
import eu.europa.ec.simpl.schemamanager.store.SchemaRepository;
import eu.europa.ec.simpl.schemamanager.validation.SchemaUpload;
import eu.europa.ec.simpl.schemamanager.validation.SchemaValidator;
import eu.europa.ec.simpl.schemamanager.validation.UploadCheck;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.apache.jena.rdf.model.Model;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The schema use cases: create, new version, revoke and the reads. The order of checks on writes is
 * the one of D55; the lifecycle is the table of D13 ({@link SchemaLifecycle}).
 */
@Service
public class SchemaService {

    static final String INITIAL_CHANGELOG = "Initial changelog entry.";
    private static final Logger LOG = LoggerFactory.getLogger(SchemaService.class);

    private final SchemaRepository repository;
    private final UploadCheck uploadCheck;
    private final SchemaValidator validator;
    private final SchemaEventPublisher eventPublisher;
    private final ProviderNotifier providerNotifier;
    private final Clock clock;

    public SchemaService(
            SchemaRepository repository,
            UploadCheck uploadCheck,
            SchemaValidator validator,
            SchemaEventPublisher eventPublisher,
            ProviderNotifier providerNotifier,
            Clock clock) {
        this.repository = repository;
        this.uploadCheck = uploadCheck;
        this.validator = validator;
        this.eventPublisher = eventPublisher;
        this.providerNotifier = providerNotifier;
        this.clock = clock;
    }

    /**
     * A create request whose parameters passed the parameter checks.
     *
     * @param name schema name
     * @param title title
     * @param description description
     * @param resourceType resource type or null
     * @param schemaType schema type
     * @param upload schema definition file
     */
    public record CreateCommand(
            String name,
            String title,
            String description,
            String resourceType,
            SchemaType schemaType,
            SchemaUpload upload) {}

    /**
     * A new-version request whose parameters passed the parameter checks.
     *
     * @param key schema key from the path and schemaType
     * @param changelog changelog
     * @param upload schema definition file
     */
    public record VersionCommand(SchemaKey key, String changelog, SchemaUpload upload) {}

    /**
     * Outcome of a write.
     *
     * @param schema the schema after the write
     * @param warnings semantic validation warnings
     */
    public record WriteResult(Schema schema, List<ValidationIssue> warnings) {}

    /**
     * Schema definition of one version.
     *
     * @param schema the schema
     * @param version the version
     * @param content the graph with its prefixes
     */
    public record VersionContent(Schema schema, SchemaVersion version, Model content) {}

    /**
     * Creates a schema with version 1 (D7, D8, D15, D55).
     *
     * @param command the request
     * @param baseUri base URI of this API for the event URIs
     * @return the stored schema and the warnings
     */
    public WriteResult create(CreateCommand command, String baseUri) {
        ResourceType resourceType = checkResourceTypeOnCreate(command);
        uploadCheck.check(command.upload());
        SchemaKey key = new SchemaKey(command.name(), command.schemaType());
        if (repository.find(key).isPresent()) {
            throw ProblemException.conflict("Schema with name '" + command.name() + "' already exists");
        }
        String scope = Schema.scopeOf(command.schemaType(), command.resourceType());
        if (command.schemaType() == SchemaType.SEARCH && repository.isPublishedInScope(scope, null)) {
            throw ProblemException.conflict(SchemaLifecycle.SEARCH_PUBLISHED_CONFLICT);
        }
        SchemaValidator.ValidatedSchema validated =
                validator.validate(command.upload(), command.schemaType(), resourceType);
        Instant now = Instant.now(clock);
        Schema draft = new Schema(
                command.name(),
                command.schemaType(),
                command.schemaType() == SchemaType.SEARCH ? null : command.resourceType(),
                command.title(),
                command.description(),
                SchemaStatus.PUBLISHED,
                Long.parseLong(Versioning.initialVersion()),
                INITIAL_CHANGELOG,
                now,
                now);
        Schema stored = repository.create(draft, INITIAL_CHANGELOG, validated.model(), now);
        LOG.info(
                "Created schema {} ({}) version {} with status {}",
                stored.name(),
                stored.schemaType(),
                stored.latestVersion(),
                stored.status());
        eventPublisher.publish(event(stored, now, now, baseUri));
        providerNotifier.schemaCreated(stored, now);
        return new WriteResult(stored, validated.warnings());
    }

    private static ResourceType checkResourceTypeOnCreate(CreateCommand command) {
        if (command.schemaType() == SchemaType.SEARCH) {
            if (command.resourceType() != null) {
                throw ProblemException.badRequest("Field 'resourceType' is not allowed when 'schemaType' is SEARCH.");
            }
            return null;
        }
        if (command.resourceType() == null) {
            throw ProblemException.badRequest("Field 'resourceType' is required when 'schemaType' is RESOURCE.");
        }
        return ResourceType.fromValue(command.resourceType())
                .orElseThrow(() -> ProblemException.badRequest("Field 'resourceType' must be one of Data, "
                        + "Application or Infrastructure, got '" + command.resourceType() + "'."));
    }

    /**
     * Creates the next version of a schema (D12, D14, D55).
     *
     * @param command the request
     * @param baseUri base URI of this API for the event URIs
     * @return the schema after the write and the warnings
     */
    public WriteResult createVersion(VersionCommand command, String baseUri) {
        uploadCheck.check(command.upload());
        Schema schema = repository
                .find(command.key())
                .orElseThrow(() ->
                        ProblemException.notFound(notFoundDetail(command.key().name())));
        boolean otherPublished =
                schema.status() == SchemaStatus.REVOKED && repository.isPublishedInScope(schema.scope(), schema.key());
        SchemaLifecycle.statusOnNewVersion(schema.status(), schema.schemaType(), otherPublished);
        ResourceType resourceType = schema.schemaType() == SchemaType.RESOURCE
                ? ResourceType.fromValue(schema.resourceType())
                        .orElseThrow(() -> new IllegalStateException("Stored resource type is unknown"))
                : null;
        SchemaValidator.ValidatedSchema validated =
                validator.validate(command.upload(), schema.schemaType(), resourceType);
        long next = Long.parseLong(Versioning.nextVersion(Long.toString(schema.latestVersion())));
        Instant now = Instant.now(clock);
        Schema stored = repository.addVersion(schema, next, command.changelog(), validated.model(), now);
        LOG.info(
                "Created version {} of schema {} ({}); status {}",
                stored.latestVersion(),
                stored.name(),
                stored.schemaType(),
                stored.status());
        eventPublisher.publish(event(stored, now, now, baseUri));
        providerNotifier.versionCreated(stored, now);
        return new WriteResult(stored, validated.warnings());
    }

    /**
     * Revokes a PUBLISHED schema (D9, D10).
     *
     * @param key the schema key
     * @param baseUri base URI of this API for the event URIs
     * @return the schema after the change
     */
    public Schema revoke(SchemaKey key, String baseUri) {
        Schema schema = repository.find(key).orElseThrow(() -> ProblemException.notFound(notFoundDetail(key.name())));
        SchemaLifecycle.checkRevoke(schema.status());
        Instant versionCreated = repository
                .findVersion(key, Long.toString(schema.latestVersion()))
                .map(SchemaVersion::created)
                .orElse(schema.modified());
        Instant now = Instant.now(clock);
        Schema revoked = repository.revoke(key, now);
        LOG.info("Revoked schema {} ({})", revoked.name(), revoked.schemaType());
        eventPublisher.publish(event(revoked, now, versionCreated, baseUri));
        providerNotifier.schemaRevoked(revoked, now);
        return revoked;
    }

    /**
     * Lists schemas (D30, D31).
     *
     * @param schemaType schema type
     * @param status status filter or null
     * @param resourceType resource type filter or null
     * @param page page
     * @param pageSize page size
     * @return the page
     */
    public PageResult<Schema> list(
            SchemaType schemaType, SchemaStatus status, String resourceType, int page, int pageSize) {
        return repository.list(schemaType, status, resourceType, page, pageSize);
    }

    /**
     * Lists the versions of a schema (D30, D31, D48).
     *
     * @param key the schema key
     * @param resourceType resource type filter or null
     * @param page page
     * @param pageSize page size
     * @return the page
     */
    public PageResult<SchemaVersion> listVersions(SchemaKey key, String resourceType, int page, int pageSize) {
        Schema schema = repository.find(key).orElseThrow(() -> ProblemException.notFound(notFoundDetail(key.name())));
        if (resourceType != null
                && (schema.resourceType() == null || !schema.resourceType().equalsIgnoreCase(resourceType))) {
            throw ProblemException.notFound(
                    "Schema with name '" + key.name() + "' and resource type '" + resourceType + "' was not found");
        }
        PageResult<SchemaVersion> result = repository.listVersions(key, page, pageSize);
        if (result.items().isEmpty()) {
            throw ProblemException.notFound(
                    "Page " + page + " of the versions of schema '" + key.name() + "' was not found");
        }
        return result;
    }

    /**
     * The latest version of a schema with its schema definition (D16).
     *
     * @param key the schema key
     * @return the content
     */
    public VersionContent latest(SchemaKey key) {
        Schema schema =
                repository.find(key).orElseThrow(() -> ProblemException.ianaNotFound(notFoundDetail(key.name())));
        SchemaVersion version = repository
                .findVersion(key, Long.toString(schema.latestVersion()))
                .orElseThrow(() -> ProblemException.ianaNotFound(notFoundDetail(key.name())));
        return new VersionContent(schema, version, repository.content(version));
    }

    /**
     * One version of a schema with its schema definition (D17, D48).
     *
     * @param key the schema key
     * @param version the version as given
     * @return the content
     */
    public VersionContent version(SchemaKey key, String version) {
        Schema schema =
                repository.find(key).orElseThrow(() -> ProblemException.ianaNotFound(notFoundDetail(key.name())));
        SchemaVersion found = repository
                .findVersion(key, version)
                .orElseThrow(() -> ProblemException.ianaNotFound(
                        "Schema version '" + version + "' not found for schema '" + key.name() + "'"));
        return new VersionContent(schema, found, repository.content(found));
    }

    static String notFoundDetail(String name) {
        return "Schema with name '" + name + "' was not found";
    }

    private static SchemaEvent event(Schema schema, Instant now, Instant versionCreated, String baseUri) {
        String schemaUri = baseUri + "/schemas/" + schema.name();
        String version = Long.toString(schema.latestVersion());
        return new SchemaEvent(
                UUID.randomUUID().toString(),
                SchemaEventType.forStatus(schema.status()),
                now.toString(),
                new SchemaEvent.Data(
                        new SchemaEvent.SchemaData(
                                schema.name(),
                                schemaUri,
                                schema.title(),
                                schema.description(),
                                schema.resourceType(),
                                schema.schemaType().name(),
                                schema.status().name()),
                        new SchemaEvent.VersionData(
                                schemaUri + "/" + version,
                                version,
                                schema.latestChangelog(),
                                versionCreated == null ? null : versionCreated.toString())));
    }
}
