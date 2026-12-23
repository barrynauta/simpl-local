package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import com.sun.net.httpserver.HttpServer;
import eu.europa.ec.simpl.domebridge.stubs.StubServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.apache.camel.CamelContext;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The whole Bridge with a real PostgreSQL and OpenBao, the two stubs and a small Identity Provider. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class BridgeTest {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse(
                    "postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93")
            .asCompatibleSubstituteFor("postgres"));
    static final GenericContainer<?> OPENBAO = new GenericContainer<>(DockerImageName.parse(
                    "quay.io/openbao/openbao@sha256:6e7c059d654591ae0bc342e9d86d7f8e8c63ecc3353d1b7ea9087da302969908"))
            .withCommand(
                    "server",
                    "-dev",
                    "-dev-root-token-id=root",
                    "-dev-listen-address=0.0.0.0:8200",
                    "-dev-no-store-token")
            .withExposedPorts(8200)
            .waitingFor(Wait.forHttp("/v1/sys/health"));
    static final WireMockServer DOME = stub("dome");
    static final WireMockServer SCHEMAS = stub("schemas");
    static final HttpServer IDENTITY = Fakes.startIdentityProvider();
    static final String OFFERINGS = "/tmf-api/productCatalogManagement/v4/productOffering";
    static final String DESCRIPTION = "{\"name\":\"Translation\",\"description\":\"Translates text\"}";
    static final String REQUEST = "{\"environment\":\"%s\",\"displayName\":\"Energy Data Space\","
            + "\"contactEmail\":\"support@energy-space.example\"}";
    static final List<ILoggingEvent> LOGS = new CopyOnWriteArrayList<>();

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final JsonMapper JSON = JsonMapper.shared();

    static {
        POSTGRES.start();
        OPENBAO.start();
        giveBridgeItsPolicy();
    }

    /** The policy of the stack: the Bridge reads and deletes its secrets, but not those named protected-. */
    private static void giveBridgeItsPolicy() {
        try {
            String policy = Files.readString(Path.of("../stack/openbao/bridge-policy.hcl"));
            send("PUT", bao("sys/policies/acl/dome-bridge"), JSON.writeValueAsString(Map.of("policy", policy)));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        String token = send(
                "POST",
                bao("auth/token/create-orphan"),
                "{\"id\":\"bridge-vault-token\",\"policies\":[\"dome-bridge\"],\"no_default_policy\":true}");
        assertThat(token).contains("bridge-vault-token");
    }

    private static URI bao(String path) {
        return URI.create("http://" + OPENBAO.getHost() + ":" + OPENBAO.getMappedPort(8200) + "/v1/" + path);
    }

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    CamelContext camel;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        String idp = "http://localhost:" + IDENTITY.getAddress().getPort();
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl() + "&connectTimeout=5&socketTimeout=10");
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> Fakes.ISSUER);
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> idp + "/keys");
        registry.add("schema-manager.base-url", SCHEMAS::baseUrl);
        registry.add("schema-manager.token-url", () -> idp + "/token");
        registry.add("openbao.url", () -> "http://" + OPENBAO.getHost() + ":" + OPENBAO.getMappedPort(8200));
        registry.add("openbao.token", () -> "bridge-vault-token");
        registry.add("management.server.port", () -> "0");
        registry.add("data-space.id", () -> "energy-ds");
        registry.add("dome.environments[0].name", () -> "${first-environment:sandbox}");
        registry.add("dome.environments[0].base-url", DOME::baseUrl);
        registry.add("dome.environments[0].token-url", () -> DOME.baseUrl() + "/oauth2/token");
        registry.add("dome.environments[1].name", () -> "${second-environment:notoken}");
        registry.add("dome.environments[1].base-url", DOME::baseUrl);
        registry.add("dome.search.timeout-ms", () -> "400");
        registry.add("dome.publication.timeout-ms", () -> "400");
        registry.add("dome.publication.retry-delays-seconds", () -> "0,0,1");
        registry.add("dome.publication.lease-seconds", () -> "3");
        registry.add("dome.publication.poll-ms", () -> "50");
        registry.add("dome.circuit.open-seconds", () -> "2");
    }

    @BeforeEach
    void cleanState() {
        jdbc.sql("TRUNCATE work_item, offering, onboarding, discovery_configuration")
                .update();
        DOME.resetAll();
        SCHEMAS.resetAll();
        closeCircuits();
        captureLogs();
        secret(
                "credentials",
                "{\"clientId\":\"energy-ds\",\"clientSecret\":\"s3cr3t-value\",\"accessToken\":\"fixed\"}");
    }

    void closeCircuits() {
        camel.getRegistry().findByType(CircuitBreaker.class).forEach(CircuitBreaker::reset);
    }

    // ---- calls to the Bridge

    /** An answer of the Bridge. */
    record Answer(int status, HttpResponse<String> http, JsonNode body) {

        Answer is(int expected) {
            assertThat(status).as(http.body()).isEqualTo(expected);
            return this;
        }

        /** Checks status and problem type, and the rules every problem follows. */
        Answer isProblem(int expected, String type) {
            is(expected);
            assertThat(http.headers().firstValue("Content-Type")).hasValue("application/problem+json");
            assertThat(text("type")).isEqualTo("urn:problem-type:simpl:domeBridge:" + type);
            assertThat(body.path("status").asInt()).isEqualTo(expected);
            assertThat(text("title")).isNotBlank();
            assertThat(text("correlationId")).matches("[0-9a-f]{32}");
            return this;
        }

        /** Checks a 400 that names exactly these fields. */
        Answer names(String... fields) {
            isProblem(400, "badRequest");
            assertThat(invalidParams()).containsExactlyInAnyOrder(fields);
            return this;
        }

        List<String> invalidParams() {
            return body.path("invalidParams")
                    .valueStream()
                    .map(param -> param.path("name").stringValue())
                    .toList();
        }

        String text(String field) {
            JsonNode value = body.at("/" + field.replace('.', '/'));
            return value.isMissingNode() || value.isNull() ? null : value.asString();
        }

        String etag() {
            return http.headers().firstValue("ETag").orElse(null);
        }
    }

    Answer call(String user, String method, String path, String body, String... headers) {
        return callWithToken(user == null ? null : Fakes.token(user), method, path, body, headers);
    }

    Answer callWithToken(String token, String method, String path, String body, String... headers) {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(20))
                .method(
                        method,
                        body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null && !List.of(headers).contains("Content-Type")) {
            request.header(
                    "Content-Type", "PATCH".equals(method) ? "application/merge-patch+json" : "application/json");
        }
        for (int i = 0; i < headers.length; i += 2) {
            request.header(headers[i], headers[i + 1]);
        }
        try {
            HttpResponse<String> answer = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
            String type = answer.headers().firstValue("Content-Type").orElse("");
            return new Answer(
                    answer.statusCode(),
                    answer,
                    type.contains("json") ? JSON.readTree(answer.body()) : JSON.createObjectNode());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    URI uri(String path) {
        return URI.create("http://localhost:" + port + "/domeBridge/v1" + path);
    }

    /** A call of the Federation Manager. */
    Answer fm(String method, String path, String body) {
        return call("fm1", method, path, body);
    }

    /** A call of the Federation Manager with If-Match. */
    Answer fm(String method, String path, String body, String ifMatch) {
        return call("fm1", method, path, body, "If-Match", ifMatch);
    }

    Answer search(String body) {
        return call("qma1", "POST", "/searches", body);
    }

    // ---- states

    void enableDiscovery() {
        fm("PUT", "/discoveryConfiguration", "{\"environment\":\"sandbox\"}").is(201);
    }

    Answer onboarding() {
        return fm("GET", "/onboarding", null);
    }

    String etag() {
        return onboarding().etag();
    }

    Answer decide(String decision) {
        return fm("POST", "/onboarding/decision", "{\"decision\":\"" + decision + "\"}", etag());
    }

    /** An onboarding in the given state, reached through the API where it is stable. */
    void onboardingIn(String state) {
        fm("POST", "/onboarding", REQUEST.formatted("sandbox")).is(201);
        switch (state) {
            case "REQUESTED" -> {}
            case "WITHDRAWN" ->
                fm("POST", "/onboarding/withdrawal", null, etag()).is(200);
            case "CLARIFICATION_REQUESTED", "APPROVED", "REJECTED" ->
                decide(state).is(200);
            case "CONNECTED" -> connect("sandbox");
            case "DEACTIVATED" -> {
                connect("sandbox");
                deactivate();
                awaitOnboarding("DEACTIVATED");
            }
            case "DEACTIVATING" -> {
                connect("sandbox");
                jdbc.sql("UPDATE onboarding SET state = 'DEACTIVATING'").update();
            }
            default -> throw new IllegalArgumentException(state);
        }
        assertThat(onboarding().text("state")).isEqualTo(state);
    }

    void connected() {
        onboardingIn("CONNECTED");
    }

    void connected(String environment) {
        fm("POST", "/onboarding", REQUEST.formatted(environment)).is(201);
        connect(environment);
    }

    private void connect(String environment) {
        decide("APPROVED").is(200);
        connectWith("credentials").is(200);
    }

    Answer connectWith(String secret) {
        return fm("PUT", "/onboarding/publicationConnection", "{\"credentialsSecretRef\":\"" + secret + "\"}", etag());
    }

    Answer deactivate() {
        return fm("POST", "/onboarding/deactivation", null, etag());
    }

    Answer publish(String service, String version) {
        return call(
                "publisher1",
                "POST",
                "/offerings",
                "{\"aiServiceId\":\"" + service + "\",\"aiServiceVersion\":\"" + version + "\",\"description\":"
                        + DESCRIPTION + "}");
    }

    Answer align(String service, String version) {
        return call(
                "publisher1",
                "PUT",
                "/offerings/" + service,
                "{\"aiServiceVersion\":\"" + version + "\",\"description\":{\"name\":\"Translation " + version
                        + "\",\"description\":\"Newer\"}}");
    }

    Answer withdraw(String service) {
        return call("publisher1", "DELETE", "/offerings/" + service, null);
    }

    Answer offering(String service) {
        return call("publisher1", "GET", "/offerings/" + service, null);
    }

    Answer published(String service) {
        publish(service, "1.0").is(202);
        return awaitOffering(service, "PUBLISHED");
    }

    /** A record in FAILED without a DOME offering. */
    void failed(String service) {
        fault("create", 1, "\"status\":400,\"reason\":\"category missing\"");
        publish(service, "1.0").is(202);
        assertThat(awaitOffering(service, "FAILED").text("domeOfferingId")).isNull();
    }

    Answer awaitOffering(String service, String state) {
        await(
                () -> state.equals(offering(service).text("state")),
                () -> offering(service).body());
        return offering(service);
    }

    Answer awaitOnboarding(String state) {
        await(() -> state.equals(onboarding().text("state")), () -> onboarding().body());
        return onboarding();
    }

    static void await(BooleanSupplier condition, java.util.function.Supplier<Object> found) {
        Instant end = Instant.now().plusSeconds(15);
        while (!condition.getAsBoolean()) {
            if (Instant.now().isAfter(end)) {
                throw new AssertionError("Not reached in time; last seen: " + found.get());
            }
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
    }

    // ---- the neighbours

    /** Orders a fault of the DOME stub for the next calls of an operation. */
    static void fault(String operation, int count, String rest) {
        admin(DOME, "/stub/faults", "{\"operation\":\"" + operation + "\",\"count\":" + count + "," + rest + "}");
    }

    static void schemaFault(String rest) {
        admin(SCHEMAS, "/stub/faults", "{\"operation\":\"any\",\"count\":-1," + rest + "}");
    }

    static void clearFaults() {
        send("DELETE", URI.create(DOME.baseUrl() + "/__admin/stub/faults"), "");
        send("DELETE", URI.create(SCHEMAS.baseUrl() + "/__admin/stub/faults"), "");
    }

    static void seedDome(String records) {
        admin(DOME, "/stub/seed", records);
    }

    static void seedSchema(String schema) {
        admin(SCHEMAS, "/stub/seed", schema);
    }

    static JsonNode state(WireMockServer stub) {
        return JSON.readTree(send("GET", URI.create(stub.baseUrl() + "/__admin/stub/state"), ""));
    }

    /** The offerings DOME holds for an AI service, retired ones too. */
    static List<JsonNode> held(String service) {
        return state(DOME)
                .valueStream()
                .filter(o -> ("energy-ds:" + service)
                        .equals(o.path("simplExternalReference").asString("")))
                .toList();
    }

    static int domeCalls(String method, String pathPattern) {
        return domeRequests(method, pathPattern).size();
    }

    static List<LoggedRequest> domeRequests(String method, String pathPattern) {
        return DOME.findAll(WireMock.requestedFor(method, WireMock.urlPathMatching(pathPattern)));
    }

    static void secret(String name, String data) {
        bao("POST", name, "{\"data\":" + data + "}");
    }

    static void deleteSecret(String name) {
        bao("DELETE", name, "");
    }

    static boolean secretExists(String name) {
        return bao("GET", name, "").contains("clientSecret");
    }

    private static String bao(String method, String name, String body) {
        return send(
                method,
                bao("secret/" + ("DELETE".equals(method) ? "metadata" : "data") + "/dome-bridge/" + name),
                body);
    }

    private static void admin(WireMockServer stub, String path, String body) {
        send("POST", URI.create(stub.baseUrl() + "/__admin" + path), body);
    }

    private static String send(String method, URI uri, String body) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("X-Vault-Token", "root")
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            return HTTP.send(request, HttpResponse.BodyHandlers.ofString()).body();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static WireMockServer stub(String name) {
        try {
            return StubServer.start(name, 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---- logs

    /** The audit entries as user, action, target and result. */
    static List<String> audit() {
        return LOGS.stream()
                .filter(event -> "audit".equals(event.getLoggerName()))
                .map(event -> event.getKeyValuePairs().stream()
                        .collect(Collectors.toMap(pair -> pair.key, pair -> pair.value.toString())))
                .map(BridgeTest::line)
                .toList();
    }

    private static String line(Map<String, String> entry) {
        assertThat(Instant.parse(entry.get("time"))).isBeforeOrEqualTo(Instant.now());
        return String.join(" ", entry.get("user"), entry.get("action"), entry.get("target"), entry.get("result"));
    }

    /** Spring Boot sets the log system up anew, so the appender is added per test when it is gone. */
    private static void captureLogs() {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        if (root.getAppender("capture") == null) {
            AppenderBase<ILoggingEvent> appender = new AppenderBase<>() {
                @Override
                protected void append(ILoggingEvent event) {
                    event.prepareForDeferredProcessing();
                    LOGS.add(event);
                }
            };
            appender.setName("capture");
            appender.setContext(root.getLoggerContext());
            appender.start();
            root.addAppender(appender);
        }
        LOGS.clear();
    }

    static String repeat(int count, java.util.function.IntFunction<String> item) {
        return IntStream.range(0, count).mapToObj(item).collect(Collectors.joining(",", "[", "]"));
    }
}
