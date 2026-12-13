package eu.europa.ec.simpl.schemamanager.service;

import eu.europa.ec.simpl.Versioning;
import eu.europa.ec.simpl.schemamanager.domain.ConflictException;
import eu.europa.ec.simpl.schemamanager.domain.NotFoundException;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaLifecycle;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.events.SchemaEvent;
import eu.europa.ec.simpl.schemamanager.events.SchemaEventPublisher;
import eu.europa.ec.simpl.schemamanager.notification.ProviderNotifier;
import eu.europa.ec.simpl.schemamanager.service.SchemaCommands.CreateSchema;
import eu.europa.ec.simpl.schemamanager.service.SchemaCommands.CreateVersion;
import eu.europa.ec.simpl.schemamanager.service.SchemaCommands.VersionContent;
import eu.europa.ec.simpl.schemamanager.service.SchemaCommands.WriteResult;
import eu.europa.ec.simpl.schemamanager.store.ResultPage;
import eu.europa.ec.simpl.schemamanager.store.SchemaFilter;
import eu.europa.ec.simpl.schemamanager.store.SchemaRepository;
import eu.europa.ec.simpl.schemamanager.store.SchemaSummary;
import eu.europa.ec.simpl.schemamanager.validation.SchemaDefinitionValidator;
import eu.europa.ec.simpl.schemamanager.validation.SchemaDefinitionValidator.ValidatedDefinition;
import eu.europa.ec.simpl.schemamanager.validation.UploadCheck;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.riot.RDFWriter;
import org.apache.jena.riot.RIOT;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Use cases of the schema operations. Applies the order of checks of D55, the lifecycle of D13 and
 * the concurrency rules of D54 (each write's check and store step runs under the write lock).
 */
public class SchemaService {

    /** Changelog of the first version of a schema (SIMPL-13353). */
    public static final String INITIAL_CHANGELOG = "Initial version.";

    private static final Logger LOG = LoggerFactory.getLogger(SchemaService.class);

    private final SchemaRepository repository;
    private final UploadCheck uploadCheck;
    private final SchemaDefinitionValidator validator;
    private final SchemaEventPublisher eventPublisher;
    private final ProviderNotifier notifier;
    private final WriteLock writeLock;
    private final Clock clock;

    /**
     * @param repository the store
     * @param uploadCheck stage 1 of validation
     * @param validator stages 2 to 4 of validation
     * @param eventPublisher schema events
     * @param notifier Provider e-mails
     * @param writeLock the lock of the atomic store step
     * @param clock the clock
     */
    public SchemaService(
            SchemaRepository repository,
            UploadCheck uploadCheck,
            SchemaDefinitionValidator validator,
            SchemaEventPublisher eventPublisher,
            ProviderNotifier notifier,
            WriteLock writeLock,
            Clock clock) {
        this.repository = repository;
        this.uploadCheck = uploadCheck;
        this.validator = validator;
        this.eventPublisher = eventPublisher;
        this.notifier = notifier;
        this.writeLock = writeLock;
        this.clock = clock;
    }

    /**
     * POST /schemas from step 4 of D55 on.
     *
     * @param command the request
     * @param uris URI builder of the request
     * @return the created schema and version
     */
    public WriteResult createSchema(CreateSchema command, UriContext uris) {
        SchemaKey key = new SchemaKey(command.name(), command.schemaType());
        Schema probe = probe(command);
        uploadCheck.check(command.fileName(), command.content());
        if (repository.find(key).isPresent()) {
            throw ConflictException.sameName(command.name());
        }
        if (command.schemaType() == SchemaType.SEARCH && repository.isPublishedInScope(probe.scope(), null)) {
            throw ConflictException.publishedSearchExists();
        }
        ResourceType resourceType = resourceTypeOf(command.schemaType(), command.resourceType());
        ValidatedDefinition definition = validator.validate(command.content(), command.schemaType(), resourceType);

        Schema schema;
        SchemaVersion version;
        try (WriteLock.Held held = writeLock.acquire()) {
            if (repository.find(key).isPresent()) {
                throw ConflictException.sameName(command.name());
            }
            SchemaStatus status = SchemaLifecycle.statusOfNewSchema(
                    command.schemaType(), repository.isPublishedInScope(probe.scope(), null));
            long first = Long.parseLong(Versioning.initialVersion());
            Instant now = now();
            schema = new Schema(
                    command.name(),
                    command.schemaType(),
                    command.resourceType(),
                    command.title(),
                    command.description(),
                    status,
                    first,
                    now,
                    now);
            version = new SchemaVersion(
                    command.name(),
                    command.schemaType(),
                    first,
                    INITIAL_CHANGELOG,
                    now,
                    repository.graphName(key, first));
            repository.create(schema, version, definition.model());
        }
        logChange("Schema created", schema, version);
        eventPublisher.publish(event(schema, version, uris));
        notifier.schemaCreated(schema, version);
        return new WriteResult(schema, version, definition.warnings());
    }

    /**
     * POST /schemas/{schemaName}/versions from step 4 of D55 on.
     *
     * @param command the request
     * @param uris URI builder of the request
     * @return the schema after the new version and the new version
     */
    public WriteResult createVersion(CreateVersion command, UriContext uris) {
        SchemaKey key = command.key();
        uploadCheck.check(command.fileName(), command.content());
        Schema schema = repository.find(key).orElseThrow(() -> notFound(key));
        if (key.schemaType() == SchemaType.SEARCH
                && schema.status() == SchemaStatus.REVOKED
                && repository.isPublishedInScope(schema.scope(), key)) {
            throw ConflictException.publishedSearchExists();
        }
        ResourceType resourceType = resourceTypeOf(key.schemaType(), schema.resourceType());
        ValidatedDefinition definition = validator.validate(command.content(), key.schemaType(), resourceType);
        long expectedLatest = schema.latestVersion();

        Schema updated;
        SchemaVersion version;
        try (WriteLock.Held held = writeLock.acquire()) {
            Schema current = repository.find(key).orElseThrow(() -> notFound(key));
            if (current.latestVersion() != expectedLatest) {
                throw ConflictException.versionExists(current.latestVersion());
            }
            SchemaStatus status =
                    SchemaLifecycle.statusAfterNewVersion(current, repository.isPublishedInScope(current.scope(), key));
            long next = Long.parseLong(Versioning.nextVersion(current.latestVersion()));
            Instant now = now();
            updated = current.withNewVersion(next, status, now);
            version = new SchemaVersion(
                    key.name(), key.schemaType(), next, command.changelog(), now, repository.graphName(key, next));
            repository.addVersion(updated, version, definition.model());
        }
        logChange("Schema version created", updated, version);
        eventPublisher.publish(event(updated, version, uris));
        notifier.versionCreated(updated, version);
        return new WriteResult(updated, version, definition.warnings());
    }

    /**
     * PATCH /schemas/{schemaName} with status REVOKED, after the request checks.
     *
     * @param key schema key
     * @param uris URI builder of the request
     * @return the revoked schema
     */
    public Schema revoke(SchemaKey key, UriContext uris) {
        SchemaLifecycle.checkRevocable(repository.find(key).orElseThrow(() -> notFound(key)));
        Schema updated;
        try (WriteLock.Held held = writeLock.acquire()) {
            Schema current = repository.find(key).orElseThrow(() -> notFound(key));
            SchemaLifecycle.checkRevocable(current);
            updated = current.withStatus(SchemaStatus.REVOKED, now());
            repository.updateStatus(updated);
        }
        Optional<SchemaVersion> latest = repository.findVersion(key, Long.toString(updated.latestVersion()));
        latest.ifPresent(version -> {
            logChange("Schema revoked", updated, version);
            eventPublisher.publish(event(updated, version, uris));
        });
        notifier.schemaRevoked(updated);
        return updated;
    }

    /**
     * GET /schemas.
     *
     * @param filter the filter
     * @param page page number, from 1
     * @param pageSize page size
     * @return the page of schemas
     */
    public ResultPage<SchemaSummary> list(SchemaFilter filter, long page, int pageSize) {
        long offset = offset(page, pageSize);
        if (offset < 0) {
            return new ResultPage<>(
                    java.util.List.of(), repository.list(filter, 0, 1).total());
        }
        return repository.list(filter, offset, pageSize);
    }

    /**
     * GET /schemas/{schemaName}/versions. An empty page is 404 (OpenAPI).
     *
     * @param key schema key
     * @param resourceTypeFilter the resourceType filter, null when absent
     * @param page page number, from 1
     * @param pageSize page size
     * @return the page of versions
     */
    public ResultPage<SchemaVersion> versions(SchemaKey key, String resourceTypeFilter, long page, int pageSize) {
        Schema schema = repository.find(key).orElseThrow(() -> notFound(key));
        if (resourceTypeFilter != null
                && (schema.schemaType() == SchemaType.SEARCH
                        || !resourceTypeFilter.equalsIgnoreCase(schema.resourceType()))) {
            throw notFound(key);
        }
        long offset = offset(page, pageSize);
        ResultPage<SchemaVersion> result =
                offset < 0 ? new ResultPage<>(java.util.List.of(), 0) : repository.listVersions(key, offset, pageSize);
        if (result.items().isEmpty()) {
            throw NotFoundException.simpl("Page " + page + " of the versions of schema '" + key.name() + "' is empty");
        }
        return result;
    }

    /**
     * GET /schemas/{schemaName}: the content of the latest version (D16).
     *
     * @param key schema key
     * @return the content
     */
    public VersionContent latestContent(SchemaKey key) {
        Schema schema = repository
                .find(key)
                .orElseThrow(() -> NotFoundException.iana(NotFoundException.schemaDetail(key.name())));
        return content(key, Long.toString(schema.latestVersion()));
    }

    /**
     * GET /schemas/{schemaName}/{version} (D17, D48).
     *
     * @param key schema key
     * @param version the version as given
     * @return the content
     */
    public VersionContent versionContent(SchemaKey key, String version) {
        repository.find(key).orElseThrow(() -> NotFoundException.iana(NotFoundException.schemaDetail(key.name())));
        return content(key, version);
    }

    private VersionContent content(SchemaKey key, String versionText) {
        SchemaVersion version = repository
                .findVersion(key, versionText)
                .orElseThrow(() -> NotFoundException.iana(
                        "Schema version '" + versionText + "' not found for schema '" + key.name() + "'"));
        Model model = repository.loadDefinition(version);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        RDFWriter.source(model)
                .format(RDFFormat.TURTLE_PRETTY)
                .set(RIOT.symTurtleDirectiveStyle, "at")
                .output(out);
        return new VersionContent(version, out.toByteArray());
    }

    private static Schema probe(CreateSchema command) {
        return new Schema(
                command.name(), command.schemaType(), command.resourceType(), null, null, null, 0, null, null);
    }

    private static ResourceType resourceTypeOf(SchemaType type, String resourceType) {
        if (type == SchemaType.SEARCH) {
            return null;
        }
        return ResourceType.fromValue(resourceType)
                .orElseThrow(() -> new IllegalStateException("Stored resource type is not known: " + resourceType));
    }

    private static long offset(long page, int pageSize) {
        if (page - 1 > Long.MAX_VALUE / pageSize) {
            return -1;
        }
        return (page - 1) * pageSize;
    }

    private SchemaEvent event(Schema schema, SchemaVersion version, UriContext uris) {
        return SchemaEvent.of(
                SchemaEventType.forStatus(schema.status()),
                schema,
                version,
                uris.schemaUri(schema.name()),
                uris.versionUri(schema.name(), version.versionString()),
                now());
    }

    private static NotFoundException notFound(SchemaKey key) {
        return NotFoundException.simpl(NotFoundException.schemaDetail(key.name()));
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }

    private static void logChange(String message, Schema schema, SchemaVersion version) {
        LOG.atInfo()
                .addKeyValue("schemaName", schema.name())
                .addKeyValue("schemaType", schema.schemaType().name())
                .addKeyValue("resourceType", schema.resourceType())
                .addKeyValue("status", schema.status().name())
                .addKeyValue("version", version.versionString())
                .log(message);
    }
}
