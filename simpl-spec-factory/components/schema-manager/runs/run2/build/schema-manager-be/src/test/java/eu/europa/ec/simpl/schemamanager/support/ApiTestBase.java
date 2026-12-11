package eu.europa.ec.simpl.schemamanager.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.store.FusekiClient;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.BooleanSupplier;
import org.apache.jena.update.UpdateFactory;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Runs the whole backend on a random port against a real Fuseki container and the HTTP stubs,
 * and talks to it over real HTTP, so filters, security, error pages and Tomcat are covered too.
 */
@AutoConfigureObservability
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class ApiTestBase {

    protected static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @LocalServerPort
    protected int port;

    @Autowired
    protected FusekiClient fuseki;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("schema-manager.store.url", FusekiTestContainer::datasetUrl);
        registry.add("schema-manager.security.jwk-set-uri", () -> TestStubs.url("/jwks"));
        registry.add("schema-manager.security.issuer", () -> Tokens.ISSUER);
        registry.add("schema-manager.vocabulary.base-url", () -> TestStubs.url("/vocabulary"));
        registry.add("schema-manager.notification.enabled", () -> "true");
        registry.add("schema-manager.notification.apprise-enabled", () -> "true");
        registry.add("schema-manager.notification.apprise-base-url", () -> TestStubs.url("/apprise"));
        registry.add("schema-manager.notification.identity-provider-base-url", () -> TestStubs.url("/idp"));
        registry.add("schema-manager.notification.authentication-provider-base-url", () -> TestStubs.url("/auth"));
        registry.add("schema-manager.webhook.initial-backoff", () -> "10ms");
        registry.add("schema-manager.webhook.read-timeout", () -> "2s");
    }

    @BeforeEach
    void cleanStore() {
        fuseki.update(UpdateFactory.create("DROP ALL"));
        TestStubs.reset();
    }

    protected String base() {
        return "http://localhost:" + port + "/v1";
    }

    /** A response with its body as text. */
    public record Response(int status, java.net.http.HttpHeaders headers, String body) {
        public JsonNode json() {
            try {
                return JSON.readTree(body);
            } catch (IOException e) {
                throw new IllegalStateException("Not JSON: " + body, e);
            }
        }

        public String header(String name) {
            return headers.firstValue(name).orElse(null);
        }
    }

    protected Response send(HttpRequest.Builder builder) {
        try {
            HttpResponse<String> response = HTTP.send(
                    builder.timeout(Duration.ofSeconds(60)).build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Response(response.statusCode(), response.headers(), response.body());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    protected HttpRequest.Builder request(String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base() + path));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    protected Response get(String path, String token) {
        return send(request(path, token).GET());
    }

    protected Response postMultipart(String path, String token, Multipart form) {
        return send(request(path, token)
                .header("Content-Type", form.contentType())
                .POST(HttpRequest.BodyPublishers.ofByteArray(form.body())));
    }

    protected Response postJson(String path, String token, String json) {
        return send(request(path, token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    protected Response patchJson(String path, String token, String json) {
        return send(request(path, token)
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(json)));
    }

    protected Response delete(String path, String token) {
        return send(request(path, token).DELETE());
    }

    /** Creates a RESOURCE schema from the offering fixture of its resource type. */
    protected Response createResource(String name, String resourceType) {
        return postMultipart(
                "/schemas",
                Tokens.admin(),
                new Multipart()
                        .field("name", name)
                        .field("title", name + " title")
                        .field("description", name + " description")
                        .field("resourceType", resourceType)
                        .file("schemaFile", name + ".ttl", "text/turtle", Fixtures.offering(resourceType)));
    }

    protected Response createSearch(String name) {
        return postMultipart(
                "/schemas",
                Tokens.admin(),
                new Multipart()
                        .field("name", name)
                        .field("title", name + " title")
                        .field("description", name + " description")
                        .field("schemaType", "SEARCH")
                        .file("schemaFile", name + ".ttl", "text/turtle", Fixtures.bytes("search.ttl")));
    }

    protected Response newVersion(String name, String schemaType, byte[] file, String changelog) {
        Multipart form = new Multipart().field("changelog", changelog);
        if (schemaType != null) {
            form.field("schemaType", schemaType);
        }
        form.file("schemaFile", name + ".ttl", "text/turtle", file);
        return postMultipart("/schemas/" + name + "/versions", Tokens.admin(), form);
    }

    protected Response revoke(String name, String query) {
        return patchJson(
                "/schemas/" + name + (query == null ? "" : "?" + query), Tokens.admin(), "{\"status\":\"REVOKED\"}");
    }

    /** Waits up to 10 seconds for a condition of asynchronous work. */
    protected static void await(BooleanSupplier condition) {
        long end = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > end) {
                throw new AssertionError("Condition not met within 10 seconds");
            }
            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
        }
    }
}
