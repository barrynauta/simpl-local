package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import java.net.http.HttpRequest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Reads, filters, paging, content negotiation and undeclared methods: D4, D6, D16, D17, D30, D31, D47, D48, D55. */
class ReadApiTest extends ApiTestBase {

    @Test
    void listFiltersAndPaging() {
        createResource("AlphaData", "Data");
        createResource("BetaData", "Data");
        createResource("GammaApp", "Application");
        createSearch("SearchOne");

        JsonNode first = get("/schemas?pageSize=2", Tokens.viewer()).json();
        assertThat(first.path("total").asLong()).isEqualTo(3);
        assertThat(first.path("totalPages").asLong()).isEqualTo(2);
        assertThat(first.path("next").asText()).isEqualTo("/schemas?schemaType=RESOURCE&page=2&pageSize=2");
        JsonNode second = get("/schemas?pageSize=2&page=2", Tokens.viewer()).json();
        assertThat(second.path("metadata")).hasSize(1);
        assertThat(second.path("next").isNull()).isTrue();
        JsonNode beyond = get("/schemas?pageSize=2&page=9", Tokens.viewer()).json();
        assertThat(beyond.path("metadata")).isEmpty();
        assertThat(beyond.path("page").asLong()).isEqualTo(9);

        JsonNode revoked = get("/schemas?status=REVOKED&resourceType=DATA", Tokens.viewer())
                .json();
        assertThat(revoked.path("total").asLong()).isEqualTo(1);
        assertThat(revoked.path("metadata").get(0).path("name").asText()).isEqualTo("BetaData");
        JsonNode published = get("/schemas?status=PUBLISHED", Tokens.viewer()).json();
        assertThat(published.path("total").asLong()).isEqualTo(2);
        JsonNode unknownType =
                get("/schemas?resourceType=LegalPerson", Tokens.viewer()).json();
        assertThat(unknownType.path("total").asLong()).isZero();
        assertThat(unknownType.path("totalPages").asLong()).isZero();
        JsonNode search = get("/schemas?schemaType=SEARCH", Tokens.viewer()).json();
        assertThat(search.path("total").asLong()).isEqualTo(1);
        JsonNode bigPage = get("/schemas?pageSize=100000", Tokens.viewer()).json();
        assertThat(bigPage.path("pageSize").asLong()).isEqualTo(100);
    }

    @Test
    void listParameterErrors() {
        assertDetail(
                get("/schemas?status=DRAFT", Tokens.viewer()),
                400,
                "Query parameter 'status' need to have value REVOKED or PUBLISHED.");
        assertDetail(
                get("/schemas?schemaType=SEARCH&resourceType=Data", Tokens.viewer()),
                400,
                "Query parameter 'resourceType' is not allowed when 'schemaType' is SEARCH.");
        assertThat(get("/schemas?page=0", Tokens.viewer()).status()).isEqualTo(400);
        assertThat(get("/schemas?pageSize=-1", Tokens.viewer()).status()).isEqualTo(400);
        assertThat(get("/schemas?page=abc", Tokens.viewer()).status()).isEqualTo(400);
        assertThat(get("/schemas?page=99999999999999999999", Tokens.viewer()).status())
                .isEqualTo(200);
        assertThat(get("/schemas?pageSize=99999999999999999999", Tokens.viewer())
                        .status())
                .isEqualTo(200);
        assertThat(get("/schemas?page=9223372036854775807", Tokens.viewer()).status())
                .isEqualTo(200);
        assertThat(get("/schemas?resourceType=x", Tokens.viewer()).status()).isEqualTo(400);
        assertThat(get("/schemas?schemaType=resource", Tokens.viewer()).status())
                .isEqualTo(400);
    }

    @Test
    void versionsOrderedByVersionSubjectAndPaged() {
        createResource("DataOne", "Data");
        for (int i = 2; i <= 11; i++) {
            assertThat(newVersion("DataOne", null, Fixtures.offering("Data"), "v" + i)
                            .status())
                    .isEqualTo(201);
        }
        JsonNode page =
                get("/schemas/DataOne/versions?pageSize=3", Tokens.viewer()).json();
        List<String> versions = new ArrayList<>();
        page.path("metadata").forEach(v -> versions.add(v.path("version").asText()));
        assertThat(versions).containsExactly("1", "10", "11");
        assertThat(page.path("total").asLong()).isEqualTo(11);
        assertThat(page.path("next").asText())
                .isEqualTo("/schemas/DataOne/versions?page=2&pageSize=3&schemaType=RESOURCE");
        JsonNode item = page.path("metadata").get(0);
        assertThat(item.path("name").asText()).isEqualTo("DataOne");
        assertThat(item.path("schemaType").asText()).isEqualTo("RESOURCE");
        assertThat(item.path("graphName").asText()).isNotBlank();
        assertThat(item.path("created").asText()).isNotBlank();
        Response beyond = get("/schemas/DataOne/versions?pageSize=3&page=5", Tokens.viewer());
        assertThat(beyond.status()).isEqualTo(404);
        assertThat(get("/schemas/DataOne/versions?resourceType=Data", Tokens.viewer())
                        .status())
                .isEqualTo(200);
        assertThat(get("/schemas/DataOne/versions?resourceType=Application", Tokens.viewer())
                        .status())
                .isEqualTo(404);
        assertThat(get("/schemas/DataOne/versions?schemaType=SEARCH", Tokens.viewer())
                        .status())
                .isEqualTo(404);
        assertThat(get("/schemas/DataOne/10", Tokens.viewer()).status()).isEqualTo(200);
        assertThat(get("/schemas/DataOne", Tokens.viewer()).header("Location")).endsWith("/schemas/DataOne/11");
    }

    @Test
    void searchVersionsWithResourceTypeIs404() {
        createSearch("SearchOne");
        assertThat(get("/schemas/SearchOne/versions?schemaType=SEARCH", Tokens.viewer())
                        .status())
                .isEqualTo(200);
        assertThat(get("/schemas/SearchOne/versions?schemaType=SEARCH&resourceType=Data", Tokens.viewer())
                        .status())
                .isEqualTo(404);
    }

    @Test
    void contentReadsUseIanaNotFound() {
        createResource("DataOne", "Data");
        Response missing = get("/schemas/Missing", Tokens.viewer());
        assertThat(missing.status()).isEqualTo(404);
        assertThat(missing.json().path("type").asText()).isEqualTo("urn:problem-type:iana:notFound");
        assertThat(missing.json().path("title").asText()).isEqualTo("Not Found");
        assertThat(missing.json().path("detail").asText()).isEqualTo("Schema with name 'Missing' was not found");
        Response version = get("/schemas/DataOne/7", Tokens.viewer());
        assertThat(version.status()).isEqualTo(404);
        assertThat(version.json().path("detail").asText())
                .isEqualTo("Schema version '7' not found for schema 'DataOne'");
        for (String odd : new String[] {"abc", "01", "0", "-1", "1.0", "99999999999999999999"}) {
            assertThat(get("/schemas/DataOne/" + odd, Tokens.viewer()).status())
                    .as(odd)
                    .isEqualTo(404);
        }
        assertThat(get("/schemas/DataOne?schemaType=SEARCH", Tokens.viewer()).status())
                .isEqualTo(404);
        assertThat(get("/schemas/DataOne?resourceType=Application", Tokens.viewer())
                        .status())
                .isEqualTo(200);
        assertThat(get("/schemas/data_one", Tokens.viewer()).status()).isEqualTo(400);
        assertThat(get("/schemas/data_one/1", Tokens.viewer()).status()).isEqualTo(400);
        assertThat(get("/schemas/DataOne/1?schemaType=X", Tokens.viewer()).status())
                .isEqualTo(400);
    }

    @Test
    void contentNegotiation() {
        createResource("DataOne", "Data");
        assertThat(accept("/schemas", "application/json").status()).isEqualTo(200);
        assertThat(accept("/schemas", "*/*").status()).isEqualTo(200);
        assertThat(accept("/schemas", "application/*;q=0.5").status()).isEqualTo(200);
        Response xml = accept("/schemas", "application/xml");
        assertThat(xml.status()).isEqualTo(406);
        assertThat(xml.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:notAcceptable");
        assertThat(accept("/schemas", "application/json;q=0").status()).isEqualTo(406);
        assertThat(accept("/schemas", "garbage///").status()).isEqualTo(406);
        assertThat(accept("/schemas/DataOne", "text/turtle").status()).isEqualTo(200);
        assertThat(accept("/schemas/DataOne/1", "text/*").status()).isEqualTo(200);
        assertThat(accept("/schemas/DataOne", "application/json").status()).isEqualTo(406);
        assertThat(accept("/schemas/DataOne/versions", "text/turtle").status()).isEqualTo(406);
    }

    @Test
    void undeclaredMethodsAre405AndUnknownPaths404() {
        Response trace = send(
                request("/schemas/DataOne/1", Tokens.admin()).method("TRACE", HttpRequest.BodyPublishers.noBody()));
        assertThat(trace.status()).isEqualTo(405);
        assertThat(trace.header("Allow")).isEqualTo("GET");
        Response options = send(
                request("/schemas/DataOne", Tokens.admin()).method("OPTIONS", HttpRequest.BodyPublishers.noBody()));
        assertThat(options.status()).isEqualTo(405);
        assertThat(options.header("Allow")).isEqualTo("GET, PATCH");
        assertThat(options.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:methodNotAllowed");
        assertThat(send(request("/webhooks/x", null).method("TRACE", HttpRequest.BodyPublishers.noBody()))
                        .header("Allow"))
                .isEqualTo("DELETE");
        assertThat(send(request("/schemas", null).method("PROPFIND", HttpRequest.BodyPublishers.noBody()))
                        .status())
                .isEqualTo(405);
        assertThat(send(request("/other", null).method("TRACE", HttpRequest.BodyPublishers.noBody()))
                        .status())
                .isEqualTo(404);
        assertThat(send(request("/schemas/A%2FB", Tokens.admin()).GET()).status())
                .isEqualTo(400);
        Response put = send(request("/schemas", Tokens.admin()).PUT(HttpRequest.BodyPublishers.ofString("{}")));
        assertThat(put.status()).isEqualTo(405);
        assertThat(put.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:methodNotAllowed");
        assertThat(put.header("Allow")).contains("GET").contains("POST");
        assertThat(delete("/schemas/DataOne", Tokens.admin()).status()).isEqualTo(405);
        assertThat(send(request("/webhooks", Tokens.admin()).method("PATCH", HttpRequest.BodyPublishers.noBody()))
                        .status())
                .isEqualTo(405);
        Response unknown = get("/unknown/path", Tokens.admin());
        assertThat(unknown.status()).isEqualTo(404);
        assertThat(unknown.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:notFound");
        assertThat(get("/schemas/A/b/c/d", Tokens.admin()).status()).isEqualTo(404);
    }

    /** SIMPL-13345/AC2-3, SIMPL-32786/AC3-4, SIMPL-13364/AC3, SIMPL-32798/AC2 and AC4, SIMPL-32788/AC2, SIMPL-20529/AC6. */
    @Test
    void lookupErrorsAndExplicitSchemaTypeOnReads() {
        createResource("DeltaData", "Data");

        assertDetail(
                get("/schemas/bad-name/versions", Tokens.viewer()),
                400,
                "Path parameter schemaName must contain only alphanumeric characters and follow PascalCase.");
        Response unknownVersions = get("/schemas/NoSuchSchema/versions", Tokens.viewer());
        assertDetail(unknownVersions, 404, "Schema with name 'NoSuchSchema' was not found");
        assertThat(unknownVersions.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:notFound");
        Response unknownSchemaVersion = get("/schemas/NoSuchSchema/1", Tokens.viewer());
        assertDetail(unknownSchemaVersion, 404, "Schema with name 'NoSuchSchema' was not found");
        assertThat(unknownSchemaVersion.json().path("type").asText()).isEqualTo("urn:problem-type:iana:notFound");

        assertThat(get("/schemas/DeltaData?schemaType=RESOURCE", Tokens.viewer())
                        .status())
                .isEqualTo(200);
        assertThat(get("/schemas/DeltaData/1?schemaType=RESOURCE", Tokens.viewer())
                        .status())
                .isEqualTo(200);
        assertThat(get("/schemas/DeltaData/1?schemaType=SEARCH", Tokens.viewer())
                        .status())
                .isEqualTo(404);

        Response notAcceptable = send(request("/schemas/DeltaData", Tokens.admin())
                .header("Accept", "text/html")
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString("{\"status\":\"REVOKED\"}")));
        assertThat(notAcceptable.status()).isEqualTo(406);
        assertThat(get("/schemas?status=PUBLISHED", Tokens.viewer()).body()).contains("DeltaData");
    }

    private Response accept(String path, String accept) {
        return send(request(path, Tokens.viewer()).header("Accept", accept).GET());
    }

    private static void assertDetail(Response response, int status, String detail) {
        assertThat(response.status()).as(response.body()).isEqualTo(status);
        assertThat(response.json().path("detail").asText()).isEqualTo(detail);
    }
}
