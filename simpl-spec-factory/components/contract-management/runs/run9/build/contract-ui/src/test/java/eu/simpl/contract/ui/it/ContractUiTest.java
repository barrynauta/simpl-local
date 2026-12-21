package eu.simpl.contract.ui.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import eu.simpl.contract.common.text.Sha256;
import eu.simpl.contract.ui.ContractUiApplication;
import eu.simpl.contract.ui.service.OfferTimeoutJob;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The UI backend with a real Postgres (Testcontainers) and an in-test Contract Manager and JWKS. */
@SpringBootTest(classes = ContractUiApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ContractUiTest {

    static final String CM_KEY = "it-key-cm";
    static final String MONITORING = "it-key-ui-monitoring";
    static final String HTML = "<p>Terms</p>";
    static final String HASH = Sha256.hexOfUtf8(HTML);
    static final JsonMapper MAPPER = JsonMapper.builder().build();
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
    static final HttpServer FAKES;
    static final String FAKES_URL;
    static final RSAKey KEY;
    static final AtomicInteger CM_STATUS = new AtomicInteger(200);
    static final List<String> CM_CALLS = new CopyOnWriteArrayList<>();

    static {
        try {
            POSTGRES.start();
            KEY = new RSAKeyGenerator(2048).keyID("ui").generate();
            FAKES = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            byte[] jwks = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            FAKES.createContext("/certs", e -> {
                e.sendResponseHeaders(200, jwks.length);
                e.getResponseBody().write(jwks);
                e.close();
            });
            FAKES.createContext("/cm", e -> {
                CM_CALLS.add(e.getRequestMethod() + " " + e.getRequestURI().getPath() + " "
                        + e.getRequestHeaders().getFirst("X-Api-Key"));
                byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
                e.sendResponseHeaders(CM_STATUS.get(), body.length);
                e.getResponseBody().write(body);
                e.close();
            });
            FAKES.start();
            FAKES_URL = "http://127.0.0.1:" + FAKES.getAddress().getPort();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("DB_URL", POSTGRES::getJdbcUrl);
        r.add("DB_USER", POSTGRES::getUsername);
        r.add("DB_PASSWORD", POSTGRES::getPassword);
        r.add("UI_API_KEY", () -> CM_KEY);
        r.add("UI_API_KEY_MONITORING", () -> MONITORING);
        r.add("CM_API_KEY_UI_BACKEND", () -> "it-key-out");
        r.add("CONTRACT_MANAGER_URL", () -> FAKES_URL + "/cm");
        r.add("CONTRACT_MANAGER_READ_TIMEOUT", () -> "PT2S");
        r.add("CONTRACT_UI_FRONTEND_URL", () -> "http://frontend.test");
        r.add("JWT_JWKS_URI", () -> FAKES_URL + "/certs");
        r.add("JWT_ISSUER", () -> "ui-issuer");
        r.add("OFFER_TIMEOUT", () -> "PT1S");
        r.add("CIRCUIT_BREAKER_OPEN_SECONDS", () -> "1");
    }

    @LocalServerPort
    int port;

    @Autowired
    OfferTimeoutJob timeoutJob;

    @Autowired
    JdbcClient jdbc;

    record Res(int status, String body) {
        JsonNode json() {
            return MAPPER.readTree(body);
        }
    }

    @BeforeEach
    void reset() {
        CM_STATUS.set(200);
    }

    Res call(String method, String path, String body, String... headers) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + (path.startsWith("/") ? "" : "/contract-ui/v1/") + path));
        for (int i = 0; i < headers.length; i += 2) {
            b.header(headers[i], headers[i + 1]);
        }
        b.method(
                method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return new Res(r.statusCode(), r.body());
    }

    static String token(String role) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer("ui-issuer")
                .audience("contract-manager")
                .expirationTime(Date.from(Instant.now().plusSeconds(120)))
                .claim("realm_access", Map.of("roles", role == null ? List.of() : List.of(role)))
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("ui").build(), claims);
        jwt.sign(new RSASSASigner(KEY));
        return jwt.serialize();
    }

    Res user(String role, String method, String path) throws Exception {
        return call(method, path, null, "Authorization", "Bearer " + token(role));
    }

    String create() throws Exception {
        String id = "c-" + UUID.randomUUID().toString().substring(0, 12);
        Res r = call(
                "POST",
                "contractOffers/" + id,
                "{\"humanReadable\":\"" + HTML + "\",\"hash\":\"" + HASH + "\",\"status\":\"CREATED\"}",
                "X-Api-Key",
                CM_KEY,
                "Content-Type",
                "application/json");
        assertThat(r.status()).as(r.body()).isEqualTo(201);
        assertThat(r.json().path("offerUrl").asString()).isEqualTo("http://frontend.test/contractOffers/" + id);
        return id;
    }

    @Test
    void createListGetAndDecide() throws Exception {
        String id = create();
        Res dup = call(
                "POST",
                "contractOffers/" + id,
                "{\"humanReadable\":\"" + HTML + "\",\"hash\":\"" + HASH + "\"}",
                "X-Api-Key",
                CM_KEY,
                "Content-Type",
                "application/json");
        assertThat(dup.status()).isEqualTo(409);
        Res list = user("CONTRACT_READ", "GET", "contractOffers?page=0&size=100");
        assertThat(list.status()).isEqualTo(200);
        assertThat(list.body()).contains(id).contains("totalItems");
        assertThat(user("CONTRACT_READ", "GET", "contractOffers").status()).isEqualTo(200);
        assertThat(user("CONTRACT_READ", "GET", "contractOffers?size=0").status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_READ", "GET", "contractOffers?size=abc").status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_READ", "GET", "contractOffers?page=1&page=2").status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_READ", "GET", "contractOffers?sort=x").status())
                .isEqualTo(400);
        Res one = user("CONTRACT_READ", "GET", "contractOffers/" + id);
        assertThat(one.json().path("status").asString()).isEqualTo("CREATED");
        assertThat(one.json().path("humanReadable").asString()).isEqualTo(HTML);
        assertThat(user("CONTRACT_READ", "GET", "contractOffers/" + id + "?x=1").status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_READ", "GET", "contractOffers/none-1").status())
                .isEqualTo(404);
        assertThat(user("CONTRACT_READ", "GET", "contractOffers/bad%20id").status())
                .isEqualTo(400);

        assertThat(user("CONTRACT_READ", "PATCH", "contractOffers/" + id + "/ACCEPTED")
                        .status())
                .isEqualTo(403);
        assertThat(call("PATCH", "contractOffers/" + id + "/ACCEPTED", null).status())
                .isEqualTo(401);
        assertThat(user(null, "GET", "contractOffers").status()).isEqualTo(403);
        Res accept = user("CONTRACT_WRITE", "PATCH", "contractOffers/" + id + "/ACCEPTED");
        assertThat(accept.status()).as(accept.body()).isEqualTo(200);
        assertThat(accept.json().path("status").asString()).isEqualTo("ACCEPTED");
        assertThat(accept.json().path("contractNegotiationId").asString()).isEqualTo(id);
        assertThat(CM_CALLS).anyMatch(c -> c.equals("PATCH /cm/contractOffers/" + id + "/accept it-key-out"));
        assertThat(user("CONTRACT_WRITE", "PATCH", "contractOffers/" + id + "/REJECTED")
                        .status())
                .isEqualTo(409);
        assertThat(user("CONTRACT_WRITE", "PATCH", "contractOffers/" + id + "/MAYBE")
                        .status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_WRITE", "PATCH", "contractOffers/none-2/REJECTED")
                        .status())
                .isEqualTo(404);

        String other = create();
        Res reject = user("CONTRACT_WRITE", "PATCH", "contractOffers/" + other + "/REJECTED");
        assertThat(reject.json().path("status").asString()).isEqualTo("REJECTED");
    }

    @Test
    void contractManagerAnswersAreMapped() throws Exception {
        String id = create();
        CM_STATUS.set(404);
        assertThat(user("CONTRACT_WRITE", "PATCH", "contractOffers/" + id + "/ACCEPTED")
                        .status())
                .isEqualTo(404);
        CM_STATUS.set(409);
        assertThat(user("CONTRACT_WRITE", "PATCH", "contractOffers/" + id + "/ACCEPTED")
                        .status())
                .isEqualTo(409);
        CM_STATUS.set(400);
        assertThat(user("CONTRACT_WRITE", "PATCH", "contractOffers/" + id + "/ACCEPTED")
                        .status())
                .isEqualTo(500);
        CM_STATUS.set(500);
        Res down = user("CONTRACT_WRITE", "PATCH", "contractOffers/" + id + "/ACCEPTED");
        assertThat(down.status()).isEqualTo(500);
        assertThat(down.body()).contains("Contract Manager unavailable");
        CM_STATUS.set(200);
        assertThat(user("CONTRACT_WRITE", "PATCH", "contractOffers/" + id + "/ACCEPTED")
                        .status())
                .isIn(200, 500);
    }

    @Test
    void createValidation() throws Exception {
        String[] json = {"Content-Type", "application/json"};
        assertThat(call(
                                "POST",
                                "contractOffers/x1",
                                "{\"humanReadable\":\"" + HTML + "\"}",
                                "X-Api-Key",
                                CM_KEY,
                                json[0],
                                json[1])
                        .status())
                .isEqualTo(400);
        assertThat(call(
                                "POST",
                                "contractOffers/x1",
                                "{\"humanReadable\":\"<script>x</script>\",\"hash\":\""
                                        + Sha256.hexOfUtf8("<script>x</script>") + "\"}",
                                "X-Api-Key",
                                CM_KEY,
                                json[0],
                                json[1])
                        .status())
                .isEqualTo(400);
        assertThat(call(
                                "POST",
                                "contractOffers/x1",
                                "{\"humanReadable\":\"" + HTML + "\",\"hash\":\"" + "0".repeat(64) + "\"}",
                                "X-Api-Key",
                                CM_KEY,
                                json[0],
                                json[1])
                        .status())
                .isEqualTo(400);
        assertThat(call(
                                "POST",
                                "contractOffers/x1",
                                "{\"humanReadable\":\"" + HTML + "\",\"hash\":\"" + HASH
                                        + "\",\"status\":\"ACCEPTED\",\"x\":1}",
                                "X-Api-Key",
                                CM_KEY,
                                json[0],
                                json[1])
                        .status())
                .isEqualTo(400);
        assertThat(call(
                                "POST",
                                "contractOffers/x1",
                                "{\"humanReadable\":\"" + HTML + "\",\"hash\":\"bad\"}",
                                "X-Api-Key",
                                CM_KEY,
                                json[0],
                                json[1])
                        .status())
                .isEqualTo(400);
        assertThat(call("POST", "contractOffers/x1", null, "X-Api-Key", CM_KEY).status())
                .isEqualTo(400);
        assertThat(call("POST", "contractOffers/x1", "{}", "X-Api-Key", MONITORING, json[0], json[1])
                        .status())
                .isEqualTo(403);
        assertThat(call("DELETE", "contractOffers/x1", null, "X-Api-Key", CM_KEY)
                        .status())
                .isEqualTo(405);
    }

    @Test
    void offersTimeOut() throws Exception {
        String id = create();
        String failing = create();
        Thread.sleep(1200);
        CM_STATUS.set(500);
        timeoutJob.run();
        assertThat(user("CONTRACT_READ", "GET", "contractOffers/" + failing)
                        .json()
                        .path("status")
                        .asString())
                .isEqualTo("CREATED");
        CM_STATUS.set(200);
        Thread.sleep(1100); // ShedLock keeps the lock for at least one second
        timeoutJob.run();
        assertThat(user("CONTRACT_READ", "GET", "contractOffers/" + id)
                        .json()
                        .path("status")
                        .asString())
                .isEqualTo("TERMINATED");
        assertThat(CM_CALLS).anyMatch(c -> c.startsWith("PATCH /cm/contractOffers/" + id + "/reject"));
    }

    @Test
    void openApiMetricsAndHealth() throws Exception {
        Res api = call("GET", "openapi.yaml", null, "X-Api-Key", MONITORING);
        assertThat(api.status()).isEqualTo(200);
        assertThat(api.body()).contains("openapi:");
        Res metrics = call("GET", "/actuator/prometheus", null, "X-Api-Key", MONITORING);
        assertThat(metrics.status()).isEqualTo(200);
        assertThat(call("GET", "/actuator/prometheus", null, "X-Api-Key", CM_KEY)
                        .status())
                .isEqualTo(403);
        assertThat(call("GET", "/contract-ui/v1/health", null).status()).isEqualTo(200);
        assertThat(call("GET", "/health", null).body()).contains("UP");
    }
}
