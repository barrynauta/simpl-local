package eu.europa.ec.simpl.schemamanager.api;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.application.SchemaService;
import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import eu.europa.ec.simpl.schemamanager.domain.PageResult;
import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.validation.SchemaUpload;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.riot.RDFWriter;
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
import org.springframework.web.util.UriComponentsBuilder;

/** The schema operations of the OpenAPI (D2) plus GET /schemas/{schemaName} (D16). */
@RestController
public class SchemaController {

    static final String TEXT_TURTLE = "text/turtle";
    private static final String FIELD = "Field";
    private static final String QUERY = "Query parameter";

    private final SchemaService service;
    private final SchemaManagerProperties.Limits limits;

    public SchemaController(SchemaService service, SchemaManagerProperties properties) {
        this.service = service;
        this.limits = properties.limits();
    }

    /**
     * GET /schemas.
     *
     * @param status status filter
     * @param resourceType resource type filter
     * @param schemaType schema type, default RESOURCE
     * @param page page
     * @param pageSize page size
     * @return the page of schema metadata
     */
    @GetMapping(value = "/schemas", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiDtos.Page<ApiDtos.SchemaListItem> listSchemas(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String pageSize) {
        SchemaStatus statusFilter = RequestChecks.status(status);
        RequestChecks.resourceType(resourceType, QUERY);
        SchemaType type = RequestChecks.schemaType(schemaType, QUERY);
        int pageNumber = RequestChecks.positive(page, "page", 1, Integer.MAX_VALUE / 2);
        int size = RequestChecks.positive(pageSize, "pageSize", 20, limits.maxPageSize());
        if (type == SchemaType.SEARCH && resourceType != null) {
            throw ProblemException.badRequest(
                    "Query parameter 'resourceType' is not allowed when 'schemaType' is SEARCH.");
        }
        PageResult<Schema> result = service.list(type, statusFilter, resourceType, pageNumber, size);
        String next = null;
        if (result.hasNext()) {
            Map<String, String> query = new LinkedHashMap<>();
            query.put("status", status);
            query.put("resourceType", resourceType);
            query.put("schemaType", schemaType);
            next = link("/schemas", query, pageNumber + 1, size);
        }
        return ApiDtos.Page.of(result, ApiDtos.SchemaListItem::of, next);
    }

    /**
     * POST /schemas: create a schema with version 1.
     *
     * @param schemaFile the schema definition
     * @param name schema name
     * @param title title
     * @param description description
     * @param resourceType resource type
     * @param schemaType schema type
     * @return 201 with the schema name, version 1 and the warnings
     * @throws IOException when the upload cannot be read
     */
    @PostMapping(
            value = "/schemas",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiDtos.CreateSchemaResponse> createSchema(
            @RequestPart(value = "schemaFile", required = false) MultipartFile schemaFile,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "resourceType", required = false) String resourceType,
            @RequestParam(value = "schemaType", required = false) String schemaType)
            throws IOException {
        SchemaUpload upload = upload(schemaFile);
        String schemaName = RequestChecks.fieldName(name);
        String schemaTitle = RequestChecks.requiredText(title, "title", limits.maxTextLength());
        String schemaDescription = RequestChecks.requiredText(description, "description", limits.maxTextLength());
        RequestChecks.resourceType(resourceType, FIELD);
        SchemaType type = RequestChecks.schemaType(schemaType, FIELD);
        SchemaService.WriteResult result = service.create(
                new SchemaService.CreateCommand(schemaName, schemaTitle, schemaDescription, resourceType, type, upload),
                baseUri());
        Schema schema = result.schema();
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(versionUri(schema.name(), schema.latestVersion()))
                .body(new ApiDtos.CreateSchemaResponse(
                        schema.name(), Long.toString(schema.latestVersion()), result.warnings()));
    }

    /**
     * PATCH /schemas/{schemaName}: revoke.
     *
     * @param schemaName schema name
     * @param resourceType ignored after its pattern check
     * @param schemaType schema type
     * @param body {"status": "REVOKED"}
     * @return the schema after the change
     */
    @PatchMapping(
            value = "/schemas/{schemaName}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiDtos.SchemaCategory revoke(
            @PathVariable String schemaName,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType,
            @RequestBody(required = false) JsonNode body) {
        RequestChecks.pathSchemaName(schemaName);
        RequestChecks.resourceType(resourceType, QUERY);
        SchemaType type = RequestChecks.schemaType(schemaType, QUERY);
        if (body == null
                || !body.isObject()
                || !body.path("status").isTextual()
                || !SchemaStatus.REVOKED.name().equals(body.get("status").asText())) {
            throw ProblemException.badRequest("Field 'status' is required and only accepts the value REVOKED.");
        }
        return ApiDtos.SchemaCategory.of(service.revoke(new SchemaKey(schemaName, type), baseUri()));
    }

    /**
     * GET /schemas/{schemaName}: the schema definition of the latest version (D16).
     *
     * @param schemaName schema name
     * @param schemaType schema type
     * @return Turtle
     */
    @GetMapping(value = "/schemas/{schemaName}", produces = TEXT_TURTLE)
    public ResponseEntity<byte[]> latest(
            @PathVariable String schemaName, @RequestParam(required = false) String schemaType) {
        RequestChecks.pathSchemaName(schemaName);
        SchemaType type = RequestChecks.schemaType(schemaType, QUERY);
        return turtle(service.latest(new SchemaKey(schemaName, type)));
    }

    /**
     * GET /schemas/{schemaName}/versions.
     *
     * @param schemaName schema name
     * @param resourceType filter
     * @param schemaType schema type
     * @param page page
     * @param pageSize page size
     * @return the page of versions
     */
    @GetMapping(value = "/schemas/{schemaName}/versions", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiDtos.Page<ApiDtos.VersionItem> listVersions(
            @PathVariable String schemaName,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String pageSize) {
        RequestChecks.pathSchemaName(schemaName);
        RequestChecks.resourceType(resourceType, QUERY);
        SchemaType type = RequestChecks.schemaType(schemaType, QUERY);
        int pageNumber = RequestChecks.positive(page, "page", 1, Integer.MAX_VALUE / 2);
        int size = RequestChecks.positive(pageSize, "pageSize", 20, limits.maxPageSize());
        SchemaKey key = new SchemaKey(schemaName, type);
        PageResult<SchemaVersion> result = service.listVersions(key, resourceType, pageNumber, size);
        String next = null;
        if (result.hasNext()) {
            Map<String, String> query = new LinkedHashMap<>();
            query.put("schemaType", type.name());
            query.put("resourceType", resourceType);
            next = link("/schemas/" + schemaName + "/versions", query, pageNumber + 1, size);
        }
        return ApiDtos.Page.of(result, ApiDtos.VersionItem::of, next);
    }

    /**
     * POST /schemas/{schemaName}/versions: create the next version.
     *
     * @param schemaName schema name
     * @param schemaFile the schema definition
     * @param changelog changelog
     * @param resourceType resource type, ignored for RESOURCE, refused for SEARCH
     * @param schemaType schema type
     * @return 201 with the new version
     * @throws IOException when the upload cannot be read
     */
    @PostMapping(
            value = "/schemas/{schemaName}/versions",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiDtos.NewVersionResponse> createVersion(
            @PathVariable String schemaName,
            @RequestPart(value = "schemaFile", required = false) MultipartFile schemaFile,
            @RequestParam(value = "changelog", required = false) String changelog,
            @RequestParam(value = "resourceType", required = false) String resourceType,
            @RequestParam(value = "schemaType", required = false) String schemaType)
            throws IOException {
        RequestChecks.pathSchemaName(schemaName);
        SchemaUpload upload = upload(schemaFile);
        String text = RequestChecks.requiredText(changelog, "changelog", limits.maxTextLength());
        RequestChecks.resourceType(resourceType, FIELD);
        SchemaType type = RequestChecks.schemaType(schemaType, FIELD);
        if (type == SchemaType.SEARCH && resourceType != null) {
            throw ProblemException.badRequest("Field 'resourceType' is not allowed when 'schemaType' is SEARCH.");
        }
        SchemaService.WriteResult result = service.createVersion(
                new SchemaService.VersionCommand(new SchemaKey(schemaName, type), text, upload), baseUri());
        Schema schema = result.schema();
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(versionUri(schema.name(), schema.latestVersion()))
                .body(ApiDtos.NewVersionResponse.of(schema, result.warnings()));
    }

    /**
     * GET /schemas/{schemaName}/{version}: the schema definition of one version (D17).
     *
     * @param schemaName schema name
     * @param version version as given
     * @param resourceType ignored after its pattern check
     * @param schemaType schema type
     * @return Turtle
     */
    @GetMapping(value = "/schemas/{schemaName}/{version}", produces = TEXT_TURTLE)
    public ResponseEntity<byte[]> version(
            @PathVariable String schemaName,
            @PathVariable String version,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String schemaType) {
        RequestChecks.pathSchemaName(schemaName);
        RequestChecks.resourceType(resourceType, QUERY);
        SchemaType type = RequestChecks.schemaType(schemaType, QUERY);
        return turtle(service.version(new SchemaKey(schemaName, type), version));
    }

    private ResponseEntity<byte[]> turtle(SchemaService.VersionContent content) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        RDFWriter.source(content.content()).format(RDFFormat.TURTLE_PRETTY).output(out);
        URI location = versionUri(content.schema().name(), content.version().version());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(TEXT_TURTLE))
                .location(location)
                .header(HttpHeaders.CONTENT_LOCATION, location.toString())
                .body(out.toByteArray());
    }

    private SchemaUpload upload(MultipartFile file) throws IOException {
        if (file == null) {
            throw ProblemException.badRequest("Field 'schemaFile' is required.");
        }
        return new SchemaUpload(file.getOriginalFilename(), file.getContentType(), file.getBytes());
    }

    private static String baseUri() {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .replaceQuery(null)
                .build()
                .toUriString();
    }

    private static URI versionUri(String name, long version) {
        return URI.create(baseUri() + "/schemas/" + name + "/" + version);
    }

    private static String link(String path, Map<String, String> query, int page, int pageSize) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(path);
        query.forEach((key, value) -> {
            if (value != null) {
                builder.queryParam(key, value);
            }
        });
        builder.queryParam("page", page).queryParam("pageSize", pageSize);
        return builder.encode().build().toUriString();
    }
}
