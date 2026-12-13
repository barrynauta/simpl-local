package eu.europa.ec.simpl.schemamanager.api;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.api.ApiPayloads.CreateSchemaResponse;
import eu.europa.ec.simpl.schemamanager.api.ApiPayloads.CreateVersionResponse;
import eu.europa.ec.simpl.schemamanager.api.ApiPayloads.SchemaCategory;
import eu.europa.ec.simpl.schemamanager.api.ApiPayloads.SchemaMetadata;
import eu.europa.ec.simpl.schemamanager.api.ApiPayloads.SchemaPage;
import eu.europa.ec.simpl.schemamanager.api.ApiPayloads.SchemaVersionMetadata;
import eu.europa.ec.simpl.schemamanager.api.ApiPayloads.VersionPage;
import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.service.SchemaCommands.CreateSchema;
import eu.europa.ec.simpl.schemamanager.service.SchemaCommands.CreateVersion;
import eu.europa.ec.simpl.schemamanager.service.SchemaCommands.VersionContent;
import eu.europa.ec.simpl.schemamanager.service.SchemaCommands.WriteResult;
import eu.europa.ec.simpl.schemamanager.service.SchemaService;
import eu.europa.ec.simpl.schemamanager.service.UriContext;
import eu.europa.ec.simpl.schemamanager.store.ResultPage;
import eu.europa.ec.simpl.schemamanager.store.SchemaFilter;
import eu.europa.ec.simpl.schemamanager.store.SchemaSummary;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The schema operations of the contract (D2). Parameters are checked here in the D55 order. */
@RestController
public class SchemaController {

    /** Media type of schema content. */
    public static final MediaType TURTLE = MediaType.parseMediaType("text/turtle;charset=UTF-8");

    private static final String QUERY = "Query parameter";
    private static final String FORM = "Form field";
    private static final long DEFAULT_PAGE_SIZE = 20;

    private final SchemaService service;
    private final SchemaManagerProperties.Limits limits;

    /**
     * @param service the schema service
     * @param properties configuration
     */
    public SchemaController(SchemaService service, SchemaManagerProperties properties) {
        this.service = service;
        this.limits = properties.limits();
    }

    /**
     * GET /schemas.
     *
     * @param status status filter
     * @param resourceType resource type filter
     * @param schemaType schema type
     * @param page page
     * @param pageSize page size
     * @return the page
     */
    @GetMapping("/schemas")
    public ResponseEntity<SchemaPage> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String pageSize) {
        SchemaStatus statusFilter = RequestRules.statusFilter(status);
        RequestRules.resourceTypePattern(resourceType, QUERY);
        SchemaType type = RequestRules.schemaType(schemaType, QUERY);
        long pageNumber = RequestRules.positive(page, "page", 1);
        int size = pageSize(pageSize);
        if (type == SchemaType.SEARCH && resourceType != null) {
            throw RequestRules.searchWithResourceType(QUERY);
        }
        String resourceTypeKey = resourceType == null ? null : resourceType.toLowerCase(Locale.ROOT);
        ResultPage<SchemaSummary> result;
        if (resourceType != null && ResourceType.fromValue(resourceType).isEmpty()) {
            result = new ResultPage<>(List.of(), 0);
        } else {
            result = service.list(new SchemaFilter(type, statusFilter, resourceTypeKey), pageNumber, size);
        }
        long totalPages = totalPages(result.total(), size);
        String next = null;
        if (pageNumber < totalPages) {
            StringBuilder link = new StringBuilder("/schemas?");
            if (statusFilter != null) {
                link.append("status=").append(statusFilter.name()).append('&');
            }
            if (resourceType != null) {
                link.append("resourceType=").append(encode(resourceType)).append('&');
            }
            link.append("schemaType=").append(type.name());
            link.append("&page=").append(pageNumber + 1).append("&pageSize=").append(size);
            next = link.toString();
        }
        List<SchemaMetadata> items =
                result.items().stream().map(SchemaMetadata::of).toList();
        return json(HttpStatus.OK).body(new SchemaPage(pageNumber, totalPages, result.total(), size, next, items));
    }

    /**
     * POST /schemas (D15).
     *
     * @param name name
     * @param title title
     * @param description description
     * @param resourceType resource type
     * @param schemaType schema type
     * @param schemaFile the Turtle file
     * @return 201 with Location
     * @throws IOException when the upload cannot be read
     */
    @PostMapping(path = "/schemas", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CreateSchemaResponse> create(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType,
            @RequestPart(required = false) MultipartFile schemaFile)
            throws IOException {
        requireFile(schemaFile);
        String checkedName = RequestRules.formSchemaName(RequestRules.requiredText(name, "name", 64));
        String checkedTitle = RequestRules.requiredText(title, "title", limits.maxTextLength());
        String checkedDescription = RequestRules.requiredText(description, "description", limits.maxTextLength());
        String checkedResourceType = emptyToNull(resourceType);
        RequestRules.resourceTypePattern(checkedResourceType, FORM);
        SchemaType type = RequestRules.schemaType(emptyToNull(schemaType), FORM);
        RequestRules.resourceTypeForCreate(type, checkedResourceType);
        UriContext uris = uris();
        WriteResult result = service.createSchema(
                new CreateSchema(
                        checkedName,
                        checkedTitle,
                        checkedDescription,
                        type,
                        checkedResourceType,
                        schemaFile.getOriginalFilename(),
                        schemaFile.getBytes()),
                uris);
        URI location = URI.create(
                uris.versionUri(result.schema().name(), result.version().versionString()));
        return json(HttpStatus.CREATED)
                .location(location)
                .body(new CreateSchemaResponse(
                        result.schema().name(), result.version().versionString(), result.warnings()));
    }

    /**
     * GET /schemas/{schemaName}: latest content (D16).
     *
     * @param schemaName name
     * @param resourceType ignored filter, pattern checked
     * @param schemaType schema type
     * @return the Turtle content
     */
    @GetMapping("/schemas/{schemaName}")
    public ResponseEntity<byte[]> latest(
            @PathVariable String schemaName,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType) {
        RequestRules.pathSchemaName(schemaName);
        RequestRules.resourceTypePattern(resourceType, QUERY);
        SchemaType type = RequestRules.schemaType(schemaType, QUERY);
        return turtle(schemaName, service.latestContent(new SchemaKey(schemaName, type)));
    }

    /**
     * GET /schemas/{schemaName}/{version} (D17).
     *
     * @param schemaName name
     * @param version version
     * @param resourceType ignored filter, pattern checked
     * @param schemaType schema type
     * @return the Turtle content
     */
    @GetMapping("/schemas/{schemaName}/{version}")
    public ResponseEntity<byte[]> version(
            @PathVariable String schemaName,
            @PathVariable String version,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType) {
        RequestRules.pathSchemaName(schemaName);
        if (version.isEmpty()) {
            throw new InvalidRequestException("Path parameter version must not be empty.");
        }
        RequestRules.resourceTypePattern(resourceType, QUERY);
        SchemaType type = RequestRules.schemaType(schemaType, QUERY);
        return turtle(schemaName, service.versionContent(new SchemaKey(schemaName, type), version));
    }

    /**
     * PATCH /schemas/{schemaName}: revoke (D9, D10).
     *
     * @param schemaName name
     * @param resourceType ignored filter, pattern checked
     * @param schemaType schema type
     * @param body the request body
     * @return the schema after the change
     */
    @PatchMapping(path = "/schemas/{schemaName}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SchemaCategory> revoke(
            @PathVariable String schemaName,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType,
            @RequestBody(required = false) JsonNode body) {
        RequestRules.pathSchemaName(schemaName);
        RequestRules.resourceTypePattern(resourceType, QUERY);
        SchemaType type = RequestRules.schemaType(schemaType, QUERY);
        JsonNode status = body == null || !body.isObject() ? null : body.get("status");
        if (status == null || !status.isTextual()) {
            throw new InvalidRequestException("Field 'status' is required and must have value REVOKED.");
        }
        if (!SchemaStatus.REVOKED.name().equals(status.textValue())) {
            throw new InvalidRequestException("Field 'status' must have value REVOKED.");
        }
        Schema schema = service.revoke(new SchemaKey(schemaName, type), uris());
        return json(HttpStatus.OK).body(SchemaCategory.of(schema));
    }

    /**
     * GET /schemas/{schemaName}/versions (D30, D31).
     *
     * @param schemaName name
     * @param resourceType resource type filter
     * @param schemaType schema type
     * @param page page
     * @param pageSize page size
     * @return the page of versions
     */
    @GetMapping("/schemas/{schemaName}/versions")
    public ResponseEntity<VersionPage> versions(
            @PathVariable String schemaName,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String pageSize) {
        RequestRules.pathSchemaName(schemaName);
        RequestRules.resourceTypePattern(resourceType, QUERY);
        SchemaType type = RequestRules.schemaType(schemaType, QUERY);
        long pageNumber = RequestRules.positive(page, "page", 1);
        int size = pageSize(pageSize);
        ResultPage<SchemaVersion> result =
                service.versions(new SchemaKey(schemaName, type), resourceType, pageNumber, size);
        long totalPages = totalPages(result.total(), size);
        String next = null;
        if (pageNumber < totalPages) {
            StringBuilder link = new StringBuilder("/schemas/")
                    .append(schemaName)
                    .append("/versions?page=")
                    .append(pageNumber + 1)
                    .append("&pageSize=")
                    .append(size)
                    .append("&schemaType=")
                    .append(type.name());
            if (resourceType != null) {
                link.append("&resourceType=").append(encode(resourceType));
            }
            next = link.toString();
        }
        List<SchemaVersionMetadata> items =
                result.items().stream().map(SchemaVersionMetadata::of).toList();
        return json(HttpStatus.OK).body(new VersionPage(pageNumber, totalPages, result.total(), size, next, items));
    }

    /**
     * POST /schemas/{schemaName}/versions (D14).
     *
     * @param schemaName name
     * @param changelog changelog
     * @param resourceType resource type, ignored for RESOURCE
     * @param schemaType schema type
     * @param schemaFile the Turtle file
     * @return 201 with Location
     * @throws IOException when the upload cannot be read
     */
    @PostMapping(path = "/schemas/{schemaName}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CreateVersionResponse> createVersion(
            @PathVariable String schemaName,
            @RequestParam(required = false) String changelog,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType,
            @RequestPart(required = false) MultipartFile schemaFile)
            throws IOException {
        RequestRules.pathSchemaName(schemaName);
        requireFile(schemaFile);
        String checkedChangelog = RequestRules.requiredText(changelog, "changelog", limits.maxTextLength());
        String checkedResourceType = emptyToNull(resourceType);
        RequestRules.resourceTypePattern(checkedResourceType, FORM);
        SchemaType type = RequestRules.schemaType(emptyToNull(schemaType), FORM);
        if (type == SchemaType.SEARCH && checkedResourceType != null) {
            throw RequestRules.searchWithResourceType(FORM);
        }
        UriContext uris = uris();
        WriteResult result = service.createVersion(
                new CreateVersion(
                        new SchemaKey(schemaName, type),
                        checkedChangelog,
                        schemaFile.getOriginalFilename(),
                        schemaFile.getBytes()),
                uris);
        URI location = URI.create(
                uris.versionUri(result.schema().name(), result.version().versionString()));
        return json(HttpStatus.CREATED)
                .location(location)
                .body(CreateVersionResponse.of(result.schema(), result.version(), result.warnings()));
    }

    private ResponseEntity<byte[]> turtle(String schemaName, VersionContent content) {
        String location = uris().versionUri(schemaName, content.version().versionString());
        return ResponseEntity.ok()
                .contentType(TURTLE)
                .header(HttpHeaders.LOCATION, location)
                .header(HttpHeaders.CONTENT_LOCATION, location)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                .body(content.turtle());
    }

    private int pageSize(String value) {
        long size = RequestRules.positive(value, "pageSize", DEFAULT_PAGE_SIZE);
        return (int) Math.min(size, limits.maxPageSize());
    }

    private static long totalPages(long total, int size) {
        return total == 0 ? 0 : (total + size - 1) / size;
    }

    private static void requireFile(MultipartFile file) {
        if (file == null) {
            throw new InvalidRequestException("Form field 'schemaFile' is required.");
        }
    }

    private static String emptyToNull(String value) {
        return Optional.ofNullable(value).filter(v -> !v.isEmpty()).orElse(null);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static ResponseEntity.BodyBuilder json(HttpStatus status) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT);
    }

    private static UriContext uris() {
        return new UriContext(
                ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString());
    }
}
