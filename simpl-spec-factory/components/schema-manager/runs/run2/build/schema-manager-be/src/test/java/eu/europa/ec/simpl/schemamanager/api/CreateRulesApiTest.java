package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.Multipart;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** POST /schemas: D4, D6, D7, D8, D15, D19, D20, D22, D23, D55. */
class CreateRulesApiTest extends ApiTestBase {

    private Multipart form(String name, String resourceType, String schemaType, String fileName, byte[] file) {
        Multipart form =
                new Multipart().field("name", name).field("title", "Title").field("description", "Description");
        if (resourceType != null) {
            form.field("resourceType", resourceType);
        }
        if (schemaType != null) {
            form.field("schemaType", schemaType);
        }
        if (file != null) {
            form.file("schemaFile", fileName, "text/turtle", file);
        }
        return form;
    }

    private Response create(Multipart form) {
        return postMultipart("/schemas", Tokens.admin(), form);
    }

    private static void assertBadRequest(Response response, String detailStart) {
        assertThat(response.status()).as(response.body()).isEqualTo(400);
        JsonNode problem = response.json();
        assertThat(problem.path("type").asText()).isEqualTo("urn:problem-type:simpl:badRequest");
        assertThat(problem.path("href").asText())
                .isEqualTo("https://www.belgif.be/specification/rest/api-guide/problems/badRequest.html");
        assertThat(problem.path("title").asText()).isEqualTo("Bad Request");
        assertThat(problem.path("instance").asText()).startsWith("urn:uuid:");
        assertThat(problem.path("detail").asText()).startsWith(detailStart);
    }

    @Test
    void secondResourceSchemaOfATypeIsStoredRevoked() {
        assertThat(createResource("DataOne", "Data").status()).isEqualTo(201);
        assertThat(createResource("DataTwo", "DATA").status()).isEqualTo(201);
        assertThat(createResource("AppOne", "Application").status()).isEqualTo(201);
        JsonNode items = get("/schemas?pageSize=10", Tokens.viewer()).json().path("metadata");
        assertThat(items).hasSize(3);
        assertThat(items.get(0).path("name").asText()).isEqualTo("AppOne");
        assertThat(items.get(0).path("status").asText()).isEqualTo("PUBLISHED");
        assertThat(items.get(1).path("status").asText()).isEqualTo("PUBLISHED");
        assertThat(items.get(2).path("name").asText()).isEqualTo("DataTwo");
        assertThat(items.get(2).path("status").asText()).isEqualTo("REVOKED");
        assertThat(items.get(2).path("resourceType").asText()).isEqualTo("DATA");
    }

    @Test
    void sameNameConflictsAlsoWhenRevoked() {
        assertThat(createResource("DataOne", "Data").status()).isEqualTo(201);
        Response same = createResource("DataOne", "Data");
        assertThat(same.status()).isEqualTo(409);
        assertThat(same.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:conflict");
        assertThat(same.json().path("detail").asText()).isEqualTo("Schema with name 'DataOne' already exists");
        assertThat(revoke("DataOne", null).status()).isEqualTo(200);
        assertThat(createResource("DataOne", "Data").status()).isEqualTo(409);
    }

    @Test
    void sameNameIsAllowedForTheOtherSchemaType() {
        assertThat(createResource("Shared", "Data").status()).isEqualTo(201);
        Response search = createSearch("Shared");
        assertThat(search.status()).as(search.body()).isEqualTo(201);
        assertThat(search.header("Location")).isEqualTo(base() + "/schemas/Shared/1");
        assertThat(get("/schemas/Shared?schemaType=SEARCH", Tokens.viewer()).status())
                .isEqualTo(200);
        JsonNode list = get("/schemas?schemaType=SEARCH", Tokens.viewer()).json();
        assertThat(list.path("metadata").get(0).has("resourceType")).isFalse();
        assertThat(list.path("metadata").get(0).path("schemaType").asText()).isEqualTo("SEARCH");
    }

    @Test
    void onlyOnePublishedSearchSchema() {
        assertThat(createSearch("SearchOne").status()).isEqualTo(201);
        Response second = createSearch("SearchTwo");
        assertThat(second.status()).isEqualTo(409);
        assertThat(second.json().path("detail").asText())
                .isEqualTo("There exists already another published search schema.");
        assertThat(revoke("SearchOne", "schemaType=SEARCH").status()).isEqualTo(200);
        assertThat(createSearch("SearchTwo").status()).isEqualTo(201);
    }

    @ParameterizedTest
    @CsvSource({
        "Data,Data,201",
        "Application,APPLICATION,201",
        "Infrastructure,INFRASTRUCTURE,201",
        "Data,Application,400",
        "Application,Infrastructure,400"
    })
    void offeringShapeMustMatchTheResourceType(String fixture, String resourceType, int expected) {
        Response response =
                create(form("Offering" + expected + fixture, resourceType, null, "o.ttl", Fixtures.offering(fixture)));
        assertThat(response.status()).as(response.body()).isEqualTo(expected);
        if (expected == 400) {
            assertThat(response.json().path("detail").asText()).startsWith("Default Properties Error: ");
            assertThat(response.json().path("issues")).isNotEmpty();
        }
    }

    @Test
    void resourceTypeRules() {
        assertBadRequest(
                create(form("NoType", null, null, "a.ttl", Fixtures.offering("Data"))),
                "Form field 'resourceType' is required");
        assertBadRequest(
                create(form("Unknown", "LegalPerson", null, "a.ttl", Fixtures.offering("Data"))),
                "Form field 'resourceType' must be one of");
        assertBadRequest(
                create(form("BadPattern", "data-schema", null, "a.ttl", Fixtures.offering("Data"))),
                "Form field 'resourceType' must contain");
        assertBadRequest(
                create(form("SearchType", "Data", "SEARCH", "a.ttl", Fixtures.bytes("search.ttl"))),
                "Form field 'resourceType' is not allowed when 'schemaType' is SEARCH.");
        assertBadRequest(
                create(form("BadSchemaType", "Data", "OTHER", "a.ttl", Fixtures.offering("Data"))),
                "Form field 'schemaType' need to have value RESOURCE or SEARCH.");
    }

    @Test
    void requiredFieldsAndPatterns() {
        assertBadRequest(create(form("NoFile", "Data", null, null, null)), "Form field 'schemaFile' is required.");
        assertBadRequest(
                create(new Multipart()
                        .field("title", "t")
                        .field("description", "d")
                        .field("resourceType", "Data")
                        .file("schemaFile", "a.ttl", "text/turtle", Fixtures.offering("Data"))),
                "Form field 'name' is required.");
        assertBadRequest(
                create(new Multipart()
                        .field("name", "NoTitle")
                        .field("description", "d")
                        .field("resourceType", "Data")
                        .file("schemaFile", "a.ttl", "text/turtle", Fixtures.offering("Data"))),
                "Form field 'title' is required.");
        assertBadRequest(
                create(new Multipart()
                        .field("name", "NoDescription")
                        .field("title", "t")
                        .field("resourceType", "Data")
                        .file("schemaFile", "a.ttl", "text/turtle", Fixtures.offering("Data"))),
                "Form field 'description' is required.");
        assertBadRequest(
                create(form("lowerCase", "Data", null, "a.ttl", Fixtures.offering("Data"))),
                "Form field 'name' must contain");
        assertBadRequest(
                create(form("Ab", "Data", null, "a.ttl", Fixtures.offering("Data"))), "Form field 'name' must contain");
        assertBadRequest(
                create(form("A".repeat(65), "Data", null, "a.ttl", Fixtures.offering("Data"))),
                "Form field 'name' must");
        assertBadRequest(
                create(new Multipart()
                        .field("name", "LongTitle")
                        .field("title", "t".repeat(1001))
                        .field("description", "d")
                        .field("resourceType", "Data")
                        .file("schemaFile", "a.ttl", "text/turtle", Fixtures.offering("Data"))),
                "Form field 'title' must not be longer than 1000 characters.");
    }

    @Test
    void fileChecksInOrder() {
        assertBadRequest(
                create(form("WrongExtension", "Data", null, "a.json", Fixtures.offering("Data"))),
                "Invalid file extension.");
        assertBadRequest(
                create(form("Binary", "Data", null, "a.ttl", new byte[] {
                    (byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13
                })),
                "Media type check error: ");
        Response syntax = create(form("Syntax", "Data", null, "a.ttl", Fixtures.bytes("syntax-error.ttl")));
        assertBadRequest(syntax, "Syntax Error: ");
        assertThat(syntax.json().path("issues").get(0).path("code").asText()).isEqualTo("syntaxError");
        assertBadRequest(
                create(form(
                        "NoShape",
                        "Data",
                        null,
                        "a.ttl",
                        "@prefix ex: <http://example.org/> . ex:a ex:b ex:c .".getBytes(StandardCharsets.UTF_8))),
                "Syntax Error: ");
        Response missing =
                create(form("Missing", "Data", null, "a.TTL", Fixtures.bytes("missing-default-property.ttl")));
        assertBadRequest(missing, "Default Properties Error: ");
        assertThat(missing.json().path("detail").asText()).contains("dcterms:identifier");
        assertThat(missing.json().path("issues").get(0).path("code").asText()).isEqualTo("defaultPropertyMissing");
        assertBadRequest(
                create(form(
                        "BadSearch",
                        null,
                        "SEARCH",
                        "s.ttl",
                        "@prefix sh: <http://www.w3.org/ns/shacl#> . <http://e/x> a sh:NodeShape ; sh:minCount \"x\" ."
                                .getBytes(StandardCharsets.UTF_8))),
                "Syntax Error: ");
    }

    @Test
    void fileExtensionComesBeforeNameConflict() {
        // D55: .ttl check (400) precedes the same-name check (409).
        assertThat(createResource("DataOne", "Data").status()).isEqualTo(201);
        Response response = create(form("DataOne", "Data", null, "a.json", Fixtures.offering("Data")));
        assertThat(response.status()).isEqualTo(400);
        assertThat(createResource("DataOne", "Data").status()).isEqualTo(409);
    }

    @Test
    void warningsOfTheSemanticStageAreReturned() {
        Response response = createResource("DataWarn", "Data");
        assertThat(response.status()).isEqualTo(201);
        JsonNode warnings = response.json().path("validationWarnings");
        assertThat(warnings).isNotEmpty();
        assertThat(warnings.get(0).path("code").asText()).isEqualTo("externalReferenceSkipped");
    }

    @Test
    void requestThatIsNotMultipartIs415() {
        Response json = postJson("/schemas", Tokens.admin(), "{\"name\":\"DataOne\"}");
        assertThat(json.status()).isEqualTo(415);
        assertThat(json.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:unsupportedMediaType");
        assertThat(json.json().path("detail").asText())
                .isEqualTo("Server refused to accept the request because the message content format is not supported.");
    }

    @Test
    void brokenMultipartIs400() {
        Response response = send(request("/schemas", Tokens.admin())
                .header("Content-Type", "multipart/form-data; boundary=abc")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(
                        "--abc\r\nContent-Disposition: form-data\r\n\r\nx")));
        assertThat(response.status()).as(response.body()).isEqualTo(400);
    }
}
