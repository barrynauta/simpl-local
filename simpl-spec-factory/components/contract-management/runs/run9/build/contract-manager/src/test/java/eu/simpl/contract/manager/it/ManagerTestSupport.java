package eu.simpl.contract.manager.it;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import eu.simpl.contract.manager.ContractManagerApplication;
import eu.simpl.contract.manager.service.ObjectStorage;
import java.io.File;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * One Contract Manager with a real Postgres and Kafka (Testcontainers), the neighbour stubs of the
 * stack (stubs/stubs.py run with python3) and a small in-test server for the UI backend and the JWKS.
 */
@SpringBootTest(
        classes = {ContractManagerApplication.class, ManagerTestSupport.ClockConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class ManagerTestSupport {

    static final String CONNECTOR = "it-key-connector";
    static final String UI_BACKEND = "it-key-ui-backend";
    static final String MONITORING = "it-key-monitoring";
    static final String PLAIN = "it-key-plain";
    static final String SELF = "did:web:participant.self.test";
    static final String OTHER = "did:web:participant.counterparty.test";
    static final String ISSUER = "test-issuer";
    static final JsonMapper MAPPER = JsonMapper.builder().build();
    static final HttpClient HTTP = HttpClient.newHttpClient();

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.3.1");
    static final Process STUBS;
    static final String STUBS_URL;
    static final HttpServer FAKES;
    static final String FAKES_URL;
    static final RSAKey KEY;
    static final AtomicInteger UI_STATUS = new AtomicInteger(201);
    static final List<String> UI_CALLS = new CopyOnWriteArrayList<>();
    static final MutableClock CLOCK = new MutableClock();

    static {
        try {
            POSTGRES.start();
            KAFKA.start();
            int port;
            try (ServerSocket socket = new ServerSocket(0)) {
                port = socket.getLocalPort();
            }
            File script = new File("../stubs/stubs.py").getCanonicalFile();
            ProcessBuilder builder = new ProcessBuilder("python3", script.getPath())
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD);
            builder.environment().put("PORT", String.valueOf(port));
            builder.environment().put("STUB_TIMEOUT_SECONDS", "3");
            builder.environment().put("VC_ISSUER_DID", "did:web:issuer.provider.test");
            STUBS = builder.start();
            STUBS_URL = "http://127.0.0.1:" + port;
            waitFor(STUBS_URL + "/connector/__calls");
            KEY = new RSAKeyGenerator(2048).keyID("it").generate();
            FAKES = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            byte[] jwks = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            FAKES.createContext("/certs", exchange -> {
                exchange.sendResponseHeaders(200, jwks.length);
                exchange.getResponseBody().write(jwks);
                exchange.close();
            });
            FAKES.createContext("/ui", exchange -> {
                UI_CALLS.add(exchange.getRequestMethod() + " "
                        + exchange.getRequestURI().getPath() + " "
                        + exchange.getRequestHeaders().getFirst("X-Api-Key") + " "
                        + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(UI_STATUS.get(), body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            FAKES.start();
            FAKES_URL = "http://127.0.0.1:" + FAKES.getAddress().getPort();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                STUBS.destroy();
                FAKES.stop(0);
            }));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void waitFor(String url) throws Exception {
        for (int i = 0; i < 100; i++) {
            try {
                if (HTTP.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofString())
                                .statusCode()
                        == 200) {
                    return;
                }
            } catch (java.io.IOException e) {
                Thread.sleep(100);
            }
        }
        throw new IllegalStateException("stubs did not start");
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("DB_URL", POSTGRES::getJdbcUrl);
        r.add("DB_USER", POSTGRES::getUsername);
        r.add("DB_PASSWORD", POSTGRES::getPassword);
        r.add("KAFKA_BOOTSTRAP", KAFKA::getBootstrapServers);
        r.add("CM_API_KEY_CONNECTOR", () -> CONNECTOR);
        r.add("CM_API_KEY_UI_BACKEND", () -> UI_BACKEND);
        r.add("CM_API_KEY_MONITORING", () -> MONITORING);
        r.add("CM_API_KEY_PLAIN", () -> PLAIN);
        r.add("UI_API_KEY", () -> "it-key-to-ui");
        r.add("COUNTERPARTY_API_KEY", () -> "it-key-counterparty");
        r.add("JWT_JWKS_URI", () -> FAKES_URL + "/certs");
        r.add("JWT_ISSUER", () -> ISSUER);
        r.add("CONNECTOR_URL", () -> STUBS_URL + "/connector");
        r.add("VC_ISSUER_URL", () -> STUBS_URL + "/vc-issuer");
        r.add("SIGNER_URL", () -> STUBS_URL + "/signer");
        r.add("WALLET_URL", () -> STUBS_URL + "/wallet");
        r.add("COUNTERPARTY_URL", () -> STUBS_URL + "/counterparty");
        r.add("CONSENT_URL", () -> STUBS_URL + "/consent");
        r.add("CONSENT_UI_URL", () -> STUBS_URL + "/consent-ui");
        r.add("PARTICIPANT_DIRECTORY_URL", () -> STUBS_URL + "/participants");
        r.add("CONTRACT_UI_URL", () -> FAKES_URL + "/ui");
        r.add("PARTICIPANT_ID", () -> SELF);
        r.add("TRUSTED_ISSUERS", () -> "did:web:issuer.provider.test,did:web:issuer.consumer.test");
        r.add("READ_TIMEOUT", () -> "PT1S");
        r.add("CIRCUIT_BREAKER_OPEN_SECONDS", () -> "2");
        r.add("TASK_POLL_MS", () -> "100");
        r.add("ESTABLISHMENT_TIMEOUT", () -> "P8D");
    }

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        Clock testClock() {
            return CLOCK;
        }
    }

    /** A clock the tests can move forward. */
    static final class MutableClock extends Clock {
        private final AtomicReference<Duration> offset = new AtomicReference<>(Duration.ZERO);

        void advance(Duration d) {
            offset.set(offset.get().plus(d));
        }

        void reset() {
            offset.set(Duration.ZERO);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.now().plus(offset.get());
        }
    }

    @MockitoBean
    ObjectStorage objectStorage;

    @Autowired
    JdbcClient jdbc;

    @LocalServerPort
    int port;

    record Res(int status, String body, HttpHeaders headers) {
        JsonNode json() {
            return MAPPER.readTree(body);
        }
    }

    record HttpHeaders(java.net.http.HttpHeaders raw) {
        String first(String name) {
            return raw.firstValue(name).orElse(null);
        }
    }

    String base() {
        return "http://localhost:" + port + "/contract/v1";
    }

    Res call(String method, String path, String body, String... headers) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(path.startsWith("http") ? path : base() + path));
        for (int i = 0; i < headers.length; i += 2) {
            b.header(headers[i], headers[i + 1]);
        }
        b.method(
                method,
                body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return new Res(r.statusCode(), r.body(), new HttpHeaders(r.headers()));
    }

    Res key(String method, String path, String body) throws Exception {
        return keyAs(CONNECTOR, method, path, body);
    }

    Res keyAs(String key, String method, String path, String body) throws Exception {
        if (body == null) {
            return call(method, path, null, "X-Api-Key", key);
        }
        return call(method, path, body, "X-Api-Key", key, "Content-Type", "application/json");
    }

    Res user(String role, String method, String path, String body) throws Exception {
        String token = token(role == null ? List.of() : List.of(role));
        if (body == null) {
            return call(method, path, null, "Authorization", "Bearer " + token);
        }
        return call(method, path, body, "Authorization", "Bearer " + token, "Content-Type", "application/json");
    }

    static String token(List<String> roles) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience("contract-manager")
                .subject("u")
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(120)))
                .claim("realm_access", Map.of("roles", roles))
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("it").build(), claims);
        jwt.sign(new RSASSASigner(KEY));
        return jwt.serialize();
    }

    static String uid() {
        return UUID.randomUUID().toString().substring(0, 12);
    }

    static ObjectNode obj() {
        return MAPPER.createObjectNode();
    }

    // stubs ---------------------------------------------------------------------------------
    static JsonNode stub(String method, String path, String body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(STUBS_URL + path));
        b.method(
                method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (body != null) {
            b.header("Content-Type", "application/json");
        }
        String text = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString()).body();
        return text.isBlank() ? MAPPER.createObjectNode() : MAPPER.readTree(text);
    }

    static void mode(String neighbour, String mode) throws Exception {
        stub("POST", "/" + neighbour + "/__control", "{\"mode\":\"" + mode + "\"}");
    }

    static void allOk() throws Exception {
        for (String n :
                List.of("connector", "vc-issuer", "signer", "wallet", "counterparty", "consent", "participants")) {
            mode(n, "OK");
        }
        stub("POST", "/signer/__validationResult", "{\"result\":\"VALID\"}");
        UI_STATUS.set(201);
    }

    static boolean stubCalled(String neighbour, Predicate<JsonNode> test) throws Exception {
        for (JsonNode call : stub("GET", "/" + neighbour + "/__calls", null)) {
            if (test.test(call)) {
                return true;
            }
        }
        return false;
    }

    /** A credential issued and signed by the stubs, as the connector would carry it. */
    static String signedVc(ObjectNode subject) throws Exception {
        ObjectNode req = obj();
        req.set("credentialSubject", subject);
        JsonNode issued = stub("POST", "/vc-issuer/credentials", req.toString());
        return stub("POST", "/signer/signatures", issued.toString()).toString();
    }

    JsonNode waitFor(String id, Predicate<JsonNode> condition) throws Exception {
        JsonNode last = null;
        for (int i = 0; i < 80; i++) {
            Res r = user("CONTRACT_WRITE", "GET", "/usageContracts/" + id, null);
            last = r.status() == 200 ? r.json() : null;
            if (last != null && condition.test(last)) {
                return last;
            }
            Thread.sleep(150);
        }
        throw new AssertionError("condition not reached for " + id + ": " + last);
    }
}
