package eu.europa.ec.simpl.offboarding.support;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base of the tests that run the whole service: one PostgreSQL container and one WireMock server per JVM, a mocked
 * KafkaTemplate, and test JWTs signed with a local RSA key whose JWKS is served by WireMock.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTest {
    public static final String ISSUER = "https://issuer.test/realms/authority";
    public static final JsonMapper JSON = JsonMapper.builder().build();
    protected static final PostgreSQLContainer<?> PG;
    protected static final WireMockServer WM;
    protected static final RSAKey KEY;
    protected static final int MANAGEMENT_PORT;
    private static final HttpClient HTTP =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    static {
        PG = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("offboarding")
                .withInitScript("db/test-roles.sql");
        PG.start();
        WM = new WireMockServer(options().dynamicPort());
        WM.start();
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test-key").generate();
            try (ServerSocket socket = new ServerSocket(0)) {
                MANAGEMENT_PORT = socket.getLocalPort();
            }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        WM.stubFor(get("/jwks").willReturn(okJson(new JWKSet(KEY.toPublicJWK()).toString())));
        WM.stubFor(post("/token")
                .willReturn(okJson("{\"access_token\":\"service-token\",\"token_type\":\"Bearer\",\"expires_in\":3600,"
                        + "\"issued_token_type\":\"urn:ietf:params:oauth:token-type:access_token\"}")));
        WM.stubFor(get(urlPathMatching("/idp/participants/[^/]+/credentials")).willReturn(okJson("{\"items\":[]}")));
        WM.stubFor(put(urlPathMatching("/idp/participants/[^/]+/status"))
                .willReturn(aResponse().withStatus(204)));
        WM.stubFor(get(urlPathMatching("/onb/participants/[^/]+/tier1Users")).willReturn(okJson("{\"userIds\":[]}")));
        WM.stubFor(get(urlPathMatching("/cat/participants/[^/]+/activeResourceDescriptionSummary"))
                .willReturn(okJson("{\"participantId\":\"x\",\"active\":0,\"countedAt\":\"2026-01-01T00:00:00Z\"}")));
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        TestPki pki = TestPki.get();
        String wm = "http://localhost:" + WM.port();
        r.add("SPRING_DATASOURCE_URL", PG::getJdbcUrl);
        r.add("OFFBOARDING_DB_USER", () -> "offboarding");
        r.add("OFFBOARDING_DB_PASSWORD", () -> "app-pw");
        r.add("OFFBOARDING_DB_OWNER_USER", () -> "offboarding_owner");
        r.add("OFFBOARDING_DB_OWNER_PASSWORD", () -> "owner-pw");
        r.add("OFFBOARDING_DB_RETENTION_PASSWORD", () -> "retention-pw");
        r.add("OFFBOARDING_KAFKA_BOOTSTRAP", () -> "localhost:1");
        r.add("OFFBOARDING_JWT_ISSUER", () -> ISSUER);
        r.add("OFFBOARDING_JWT_JWK_SET_URI", () -> wm + "/jwks");
        r.add("OFFBOARDING_DATA_SPACE_NAME", () -> "Test Space");
        r.add("OFFBOARDING_AUTHORITY_NAME", () -> "Test Authority");
        r.add("OFFBOARDING_AUTHORITY_CONTACT", () -> "authority@example.org");
        r.add("OFFBOARDING_IDP_BASE_URL", () -> wm + "/idp");
        r.add("OFFBOARDING_CATALOGUE_BASE_URL", () -> wm + "/cat");
        r.add("OFFBOARDING_ONBOARDING_BASE_URL", () -> wm + "/onb");
        r.add("OFFBOARDING_USERSROLES_BASE_URL", () -> wm + "/ur");
        r.add("OFFBOARDING_AGENT_CLIENT_CERT", () -> pki.file("client.pem"));
        r.add("OFFBOARDING_AGENT_CLIENT_KEY", () -> pki.file("client-key.pem"));
        r.add("OFFBOARDING_AGENT_CA", () -> pki.file("ca.pem"));
        r.add("OFFBOARDING_ALLOWED_AGENT_SUFFIXES", () -> ".agents.invalid");
        r.add("OFFBOARDING_OWN_ADDRESS_RANGES", () -> "203.0.113.0/24");
        r.add("OFFBOARDING_TOKEN_URI", () -> wm + "/token");
        r.add("OFFBOARDING_CLIENT_ID", () -> "offboarding-be");
        r.add("OFFBOARDING_CLIENT_SECRET", () -> "secret");
        r.add("OFFBOARDING_EXCHANGE_AUDIENCE", () -> "idp");
        r.add("OFFBOARDING_RETRY_WAITS", () -> "PT0.01S,PT0.02S");
        r.add("OFFBOARDING_CALL_TIMEOUT", () -> "PT3S");
        r.add("OFFBOARDING_TEST_CLOCK", () -> "true");
        r.add("OFFBOARDING_EXPIRY_JOB_INTERVAL", () -> "PT10H");
        r.add("OFFBOARDING_RECOVERY_JOB_INTERVAL", () -> "PT10H");
        r.add("OFFBOARDING_OUTBOX_RELAY_INTERVAL", () -> "PT10H");
        r.add("OFFBOARDING_RETENTION_JOB_INTERVAL", () -> "PT10H");
        r.add("offboarding.management-port", () -> MANAGEMENT_PORT);
    }

    @MockitoBean
    protected KafkaTemplate<String, String> kafka;

    @Value("${local.server.port}")
    protected int port;

    @BeforeEach
    void kafkaAnswers() {
        when(kafka.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.completedFuture(null));
    }

    /** A signed operator token; with the role IATTR_M in realm_access when {@code withRole}. */
    public static String token(String subject, boolean withRole) {
        try {
            Instant now = Instant.now();
            JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                    .issuer(ISSUER)
                    .subject(subject)
                    .audience("offboarding-be")
                    .issueTime(Date.from(now.minusSeconds(5)))
                    .expirationTime(Date.from(now.plusSeconds(600)));
            if (withRole) {
                claims.claim("realm_access", Map.of("roles", List.of("IATTR_M")));
            }
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build(), claims.build());
            jwt.sign(new RSASSASigner(KEY));
            return jwt.serialize();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    protected HttpResponse<String> call(String method, String path, String body, String... headers) {
        return callOn(port, method, path, body, headers);
    }

    protected static HttpResponse<String> callOn(int port, String method, String path, String body, String... headers) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(30))
                .method(
                        method,
                        body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        for (int i = 0; i + 1 < headers.length; i += 2) {
            b.header(headers[i], headers[i + 1]);
        }
        try {
            return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** A call with an operator token that has the role. */
    protected HttpResponse<String> operator(String subject, String method, String path, String body) {
        return body == null
                ? call(method, path, null, "Authorization", "Bearer " + token(subject, true))
                : call(
                        method,
                        path,
                        body,
                        "Authorization",
                        "Bearer " + token(subject, true),
                        "Content-Type",
                        "application/json");
    }

    public static JsonNode json(String text) {
        return JSON.readTree(text);
    }

    /** Stubs getParticipant at the Identity Provider. */
    protected static void participant(UUID id, String status, String roles, String agents, String email) {
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id))
                .willReturn(okJson("{\"participantId\":\"" + id + "\",\"organization\":\"Org " + id
                        + "\",\"applicantEmail\":" + (email == null ? "null" : "\"" + email + "\"")
                        + ",\"isAuthority\":false,\"status\":\"" + status + "\",\"participantRoles\":" + roles
                        + ",\"agents\":" + agents + "}")));
    }

    protected static void status(UUID id, String status) {
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/status"))
                .willReturn(okJson("{\"status\":\"" + status + "\"}")));
    }
}
