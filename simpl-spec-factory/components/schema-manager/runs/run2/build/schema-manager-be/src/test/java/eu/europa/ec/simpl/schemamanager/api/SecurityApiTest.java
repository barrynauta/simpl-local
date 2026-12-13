package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.Multipart;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Token checks and the role table (D26, D27, D28, OWT-A07). */
class SecurityApiTest extends ApiTestBase {

    static Stream<String> badTokens() {
        return Stream.of(
                null, "not-a-jwt", Tokens.expired(), Tokens.wrongAudience(), Tokens.wrongIssuer(), Tokens.wrongKey());
    }

    @ParameterizedTest
    @MethodSource("badTokens")
    void everyOperationNeedsAValidToken(String token) {
        for (Response response : new Response[] {
            get("/schemas", token),
            get("/schemas/DataOffering", token),
            get("/schemas/DataOffering/1", token),
            get("/schemas/DataOffering/versions", token),
            patchJson("/schemas/DataOffering", token, "{\"status\":\"REVOKED\"}"),
            postJson("/webhooks", token, "{}"),
            get("/webhooks", token),
            delete("/webhooks/12345678-1234-1234-1234-123456789abc", token)
        }) {
            assertThat(response.status()).isEqualTo(401);
            JsonNode problem = response.json();
            assertThat(problem.path("type").asText()).isEqualTo("urn:problem-type:simpl:unauthorized");
            assertThat(problem.path("title").asText()).isEqualTo("Invalid or expired token");
            assertThat(problem.path("detail").asText()).isEqualTo("Invalid or expired token");
            assertThat(problem.path("status").asInt()).isEqualTo(401);
            assertThat(response.header("Content-Type")).startsWith("application/problem+json");
        }
    }

    @Test
    void viewerCannotWrite() {
        Response create = postMultipart(
                "/schemas",
                Tokens.viewer(),
                new Multipart()
                        .field("name", "DataOffering")
                        .field("title", "t")
                        .field("description", "d")
                        .field("resourceType", "Data")
                        .file("schemaFile", "a.ttl", "text/turtle", Fixtures.offering("Data")));
        assertForbidden(create);
        assertForbidden(patchJson("/schemas/DataOffering", Tokens.viewer(), "{\"status\":\"REVOKED\"}"));
        assertForbidden(send(request("/schemas/DataOffering/versions", Tokens.viewer())
                .header("Content-Type", "multipart/form-data; boundary=x")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString("--x--\r\n"))));
        assertForbidden(get("/webhooks", Tokens.viewer()));
        assertForbidden(delete("/webhooks/12345678-1234-1234-1234-123456789abc", Tokens.viewer()));
        assertThat(get("/schemas", Tokens.viewer()).status()).isEqualTo(200);
    }

    @Test
    void userWithoutRoleCanOnlySubscribe() {
        assertForbidden(get("/schemas", Tokens.noRole()));
        assertForbidden(get("/schemas/DataOffering", Tokens.noRole()));
        Response subscribe = postJson(
                "/webhooks",
                Tokens.noRole(),
                "{\"targetUrl\":\"https://catalogue.example.com/hook\",\"events\":[\"SchemaPublished\"]}");
        assertThat(subscribe.status()).as(subscribe.body()).isEqualTo(201);
    }

    @Test
    void publicEndpoints() {
        Response openApi = get("/openapi.yaml", null);
        assertThat(openApi.status()).isEqualTo(200);
        assertThat(openApi.body()).contains("openapi: 3.0.1").contains("/schemas/{schemaName}/{version}");
        assertThat(openApi.body()).doesNotContain("/vocabularies");
        assertThat(get("/actuator/health/liveness", null).status()).isEqualTo(200);
        assertThat(get("/actuator/health/readiness", null).status()).isEqualTo(200);
        assertThat(get("/actuator/prometheus", null).status()).isEqualTo(401);
        assertThat(get("/actuator/prometheus", Tokens.viewer()).status()).isEqualTo(403);
        Response metrics = get("/actuator/prometheus", Tokens.admin());
        assertThat(metrics.status()).isEqualTo(200);
        assertThat(metrics.body()).contains("http_server_requests");
    }

    @Test
    void correlationIdIsEchoed() {
        Response response = send(request("/schemas", Tokens.viewer())
                .header("X-Correlation-ID", "abc-123")
                .GET());
        assertThat(response.header("X-Correlation-ID")).isEqualTo("abc-123");
        Response generated = get("/schemas", Tokens.viewer());
        assertThat(generated.header("X-Correlation-ID")).isNotBlank();
        Response unsafe = send(request("/schemas", Tokens.viewer())
                .header("X-Correlation-ID", "bad value\t<script>")
                .GET());
        assertThat(unsafe.header("X-Correlation-ID")).isNotEqualTo("bad value\t<script>");
    }

    private static void assertForbidden(Response response) {
        assertThat(response.status()).as(response.body()).isEqualTo(403);
        assertThat(response.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:forbidden");
        assertThat(response.json().path("detail").asText()).isEqualTo("Access to the requested resource is forbidden.");
    }
}
