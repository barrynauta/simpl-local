package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.support.ApiTestBase;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import eu.europa.ec.simpl.schemamanager.support.StubHttpServer;
import eu.europa.ec.simpl.schemamanager.support.TestStubs;
import eu.europa.ec.simpl.schemamanager.support.Tokens;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Webhook subscriptions and schema event delivery: D24, D28, D29. */
class WebhookApiTest extends ApiTestBase {

    private Response subscribe(String targetUrl, String events) {
        return postJson("/webhooks", Tokens.admin(), "{\"targetUrl\":\"" + targetUrl + "\",\"events\":" + events + "}");
    }

    @Test
    void subscribeListDelete() {
        Response created = subscribe(
                "https://Catalogue.Example.com:443/internal/events", "[\"SchemaPublished\",\"SchemaRevoked\"]");
        assertThat(created.status()).as(created.body()).isEqualTo(201);
        String id = created.json().path("webhookId").asText();
        assertThat(id).matches("[0-9a-f-]{36}");
        assertThat(created.json().path("targetUrl").asText())
                .isEqualTo("https://catalogue.example.com/internal/events");
        Response duplicate =
                subscribe("https://catalogue.example.com/internal/events", "[\"SchemaRevoked\",\"SchemaPublished\"]");
        assertThat(duplicate.status()).isEqualTo(409);
        assertThat(duplicate.json().path("detail").asText())
                .isEqualTo("Webhook with the same targetUrl and events already exists.");
        assertThat(subscribe("https://catalogue.example.com/internal/events", "[\"SchemaRevoked\"]")
                        .status())
                .isEqualTo(201);

        Response list = get("/webhooks", Tokens.admin());
        assertThat(list.status()).isEqualTo(200);
        assertThat(list.json().isArray()).isTrue();
        assertThat(list.json()).hasSize(2);

        assertThat(delete("/webhooks/" + id, Tokens.admin()).status()).isEqualTo(204);
        Response gone = delete("/webhooks/" + id, Tokens.admin());
        assertThat(gone.status()).isEqualTo(404);
        assertThat(gone.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:notFound");
        assertThat(gone.json().path("detail").asText()).isEqualTo("Webhook with id '" + id + "' was not found");
        assertThat(delete("/webhooks/not-a-uuid", Tokens.admin()).status()).isEqualTo(404);
    }

    @ParameterizedTest
    @ValueSource(strings = {"url", "not-a-url", "http://", "ftp://invalid.com", "", "https:///path", "//host/path"})
    void invalidTargetUrls(String url) {
        Response response = subscribe(url, "[\"SchemaPublished\"]");
        assertThat(response.status()).isEqualTo(400);
        assertThat(response.json().path("detail").asText()).isEqualTo("The targetUrl is invalid or malformed.");
    }

    @Test
    void eventRules() {
        String url = "https://catalogue.example.com/hook";
        assertThat(subscribe(url, "[]").status()).isEqualTo(400);
        assertThat(subscribe(url, "[\"SchemaPublished\",\"SchemaPublished\"]").status())
                .isEqualTo(400);
        Response unknown = subscribe(url, "[\"test\"]");
        assertThat(unknown.status()).isEqualTo(406);
        assertThat(unknown.json().path("type").asText()).isEqualTo("urn:problem-type:simpl:notAcceptable");
        assertThat(unknown.json().path("detail").asText())
                .isEqualTo("'test' is not a valid event type. Valid event types are: SchemaPublished, SchemaRevoked");
        assertThat(subscribe(url, "\"SchemaPublished\"").status()).isEqualTo(400);
        assertThat(subscribe(url, "[1]").status()).isEqualTo(400);
        assertThat(postJson("/webhooks", Tokens.admin(), "{\"events\":[\"SchemaPublished\"]}")
                        .status())
                .isEqualTo(400);
        assertThat(postJson("/webhooks", Tokens.admin(), "[]").status()).isEqualTo(400);
        assertThat(postJson("/webhooks", Tokens.admin(), "{bad").status()).isEqualTo(400);
        Response form = send(request("/webhooks", Tokens.admin())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString("targetUrl=x")));
        assertThat(form.status()).isEqualTo(415);
    }

    @Test
    void eventsAreDeliveredBeforeTheAnswer() throws IOException {
        subscribe(TestStubs.url("/hook/all"), "[\"SchemaPublished\",\"SchemaRevoked\"]");
        subscribe(TestStubs.url("/hook/revoked"), "[\"SchemaRevoked\"]");

        createResource("DataOne", "Data");
        List<StubHttpServer.Recorded> all = TestStubs.requests("/hook/all");
        assertThat(all).hasSize(1);
        JsonNode event = JSON.readTree(all.get(0).body());
        assertThat(event.path("eventType").asText()).isEqualTo("SchemaPublished");
        assertThat(event.path("eventId").asText()).isNotBlank();
        assertThat(event.path("timestamp").asText()).isNotBlank();
        assertThat(event.path("data").path("schema").path("name").asText()).isEqualTo("DataOne");
        assertThat(event.path("data").path("schema").path("uri").asText()).isEqualTo(base() + "/schemas/DataOne");
        assertThat(event.path("data").path("schema").path("status").asText()).isEqualTo("PUBLISHED");
        assertThat(event.path("data").path("version").path("uri").asText()).isEqualTo(base() + "/schemas/DataOne/1");
        assertThat(event.path("data").path("version").path("version").asText()).isEqualTo("1");
        assertThat(all.get(0).headers().get("Content-type").get(0)).startsWith("application/json");
        assertThat(TestStubs.requests("/hook/revoked")).isEmpty();

        createResource("DataTwo", "Data");
        assertThat(TestStubs.requests("/hook/revoked")).hasSize(1);
        assertThat(JSON.readTree(TestStubs.requests("/hook/revoked").get(0).body())
                        .path("eventType")
                        .asText())
                .isEqualTo("SchemaRevoked");

        newVersion("DataOne", null, Fixtures.offering("Data"), "v2");
        newVersion("DataTwo", null, Fixtures.offering("Data"), "v2");
        revoke("DataOne", null);
        revoke("DataOne", null);
        List<String> types = TestStubs.requests("/hook/all").stream()
                .map(r -> {
                    try {
                        return JSON.readTree(r.body()).path("eventType").asText();
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                })
                .toList();
        assertThat(types)
                .containsExactly(
                        "SchemaPublished", "SchemaRevoked", "SchemaPublished", "SchemaRevoked", "SchemaRevoked");
        createSearch("SearchOne");
        assertThat(TestStubs.requests("/hook/all")).hasSize(6);
    }

    @Test
    void failingReceiverIsRetriedAndDroppedAfterTenFailures() {
        subscribe(TestStubs.url("/hook/failing"), "[\"SchemaPublished\",\"SchemaRevoked\"]");
        TestStubs.HOOK_STATUS.set(500);
        Response created = createResource("DataOne", "Data");
        assertThat(created.status()).isEqualTo(201);
        assertThat(TestStubs.requests("/hook/failing")).hasSize(3);
        for (int i = 0; i < 9; i++) {
            assertThat(newVersion("DataOne", null, Fixtures.offering("Data"), "v")
                            .status())
                    .isEqualTo(201);
        }
        assertThat(TestStubs.requests("/hook/failing")).hasSize(30);
        assertThat(get("/webhooks", Tokens.admin()).json()).isEmpty();
    }

    @Test
    void successResetsTheFailureCount() {
        subscribe(TestStubs.url("/hook/flaky"), "[\"SchemaPublished\"]");
        TestStubs.HOOK_STATUS.set(500);
        createResource("DataOne", "Data");
        TestStubs.HOOK_STATUS.set(200);
        newVersion("DataOne", null, Fixtures.offering("Data"), "v");
        TestStubs.HOOK_STATUS.set(500);
        for (int i = 0; i < 9; i++) {
            newVersion("DataOne", null, Fixtures.offering("Data"), "v");
        }
        assertThat(get("/webhooks", Tokens.admin()).json()).hasSize(1);
    }
}
