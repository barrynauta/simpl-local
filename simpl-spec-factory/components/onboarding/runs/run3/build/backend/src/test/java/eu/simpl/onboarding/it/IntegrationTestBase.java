package eu.simpl.onboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts the backend once against a real PostgreSQL (Testcontainers) and an in-process WireMock that serves the
 * stack's stub mappings, a JWKS for the test tokens and the Keycloak token and admin endpoints. Every test creates
 * its own data with a unique run id, like the black-box suite.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTestBase {

    static final String ISSUER = "http://issuer.test/realms/simpl";
    static final ObjectMapper JSON = JsonMapper.builder().build();
    static final RSAKey KEY;
    static final RSAKey OTHER_KEY;
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
    static final WireMockServer STUBS;

    static {
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test").generate();
            OTHER_KEY = new RSAKeyGenerator(2048).keyID("test").generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        POSTGRES.start();
        STUBS = new WireMockServer(options()
                .dynamicPort()
                .usingFilesUnderDirectory(Path.of("..", "stack", "wiremock").toString())
                .globalTemplating(true));
        STUBS.start();
        STUBS.stubFor(get(urlPathEqualTo("/jwks"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(new JWKSet(KEY.toPublicJWK()).toString())));
        STUBS.stubFor(post(urlPathEqualTo("/realms/simpl/protocol/openid-connect/token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"access_token\":\"service-token\",\"expires_in\":300}")));
        STUBS.stubFor(get(urlPathEqualTo("/admin/realms/simpl/groups"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("[{\"id\":\"g-applicants\",\"name\":\"applicants\"}]")));
        STUBS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.put(
                        urlPathMatching("/admin/realms/simpl/users/[^/]+/groups/g-applicants"))
                .willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(get(urlPathEqualTo("/admin/realms/simpl/roles/NOTARY/users"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("[{\"email\":\"notary1@example.org\",\"firstName\":\"Nora\",\"enabled\":true}]")));
        STUBS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.delete(
                        urlPathMatching("/admin/realms/simpl/users/[^/]+"))
                .willReturn(aResponse().withStatus(204)));
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        String stubs = STUBS.baseUrl();
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("management.server.port", () -> "-1");
        registry.add("onboarding.api-port", () -> "0");
        registry.add("onboarding.token-issuer", () -> ISSUER);
        registry.add("onboarding.jwk-set-uri", () -> stubs + "/jwks");
        registry.add("onboarding.keycloak.admin-url", () -> stubs);
        registry.add("onboarding.keycloak.client-secret", () -> "secret");
        registry.add("onboarding.dependencies.identity-provider-url", () -> stubs + "/idp");
        registry.add("onboarding.dependencies.security-attributes-provider-url", () -> stubs + "/sap");
        registry.add("onboarding.dependencies.users-roles-url", () -> stubs + "/usersroles");
        registry.add("onboarding.dependencies.tier1-auth-url", () -> stubs + "/t1auth");
        registry.add(
                "onboarding.eidas.trust-list-file",
                () -> Path.of("..", "stack", "eidas", "trust-list.pem")
                        .toAbsolutePath()
                        .toString());
        registry.add("onboarding.expiry-hour-length", () -> "PT1S");
        registry.add("onboarding.expiry-job-interval", () -> "PT1H");
        registry.add("onboarding.stuck-job-interval", () -> "PT1H");
        registry.add("onboarding.retention-job-interval", () -> "PT1H");
        registry.add("onboarding.account-deletion-job-interval", () -> "PT1H");
        registry.add("onboarding.mail-job-interval", () -> "PT1H");
        registry.add("onboarding.validation-allowed-hosts", () -> "localhost");
        registry.add("onboarding.max-requests-per-applicant", () -> "10000");
    }

    @MockitoBean
    protected JavaMailSender mailSender;

    @LocalServerPort
    protected int port;

    protected final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    protected String run;

    @BeforeEach
    void newRun() {
        run = UUID.randomUUID().toString().substring(0, 8);
    }

    /** A test user: a fixed subject per name, so the same user keeps the same identity across tests. */
    protected record User(String name, List<String> roles, String authProvider) {
        String sub() {
            return UUID.nameUUIDFromBytes(("user/" + name).getBytes(StandardCharsets.UTF_8))
                    .toString();
        }
    }

    protected static final User APPLICANT = new User("applicant1", List.of("APPLICANT"), null);
    protected static final User APPLICANT2 = new User("applicant2", List.of("APPLICANT"), null);
    protected static final User NEWUSER = new User("newuser1", List.of(), null);
    protected static final User NOTARY = new User("notary1", List.of("NOTARY"), null);
    protected static final User MANAGER = new User("manager1", List.of("T2IAA_M"), null);
    protected static final User OTHER = new User("other1", List.of("SD_PUBLISHER"), null);
    protected static final User EIDAS = new User("eidas1", List.of(), "EIDAS");

    protected static String token(User user) {
        return sign(KEY, claims(user).build());
    }

    protected static JWTClaimsSet.Builder claims(User user) {
        Instant now = Instant.now();
        JWTClaimsSet.Builder b = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(List.of("onboarding-be"))
                .subject(user.sub())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(600)))
                .claim("preferred_username", user.name())
                .claim("email", user.name() + "@example.org")
                .claim("given_name", "Given " + user.name())
                .claim("family_name", "Family")
                .claim("realm_access", Map.of("roles", user.roles()));
        if (user.authProvider() != null) {
            b.claim("authProvider", user.authProvider());
        }
        return b;
    }

    protected static String sign(RSAKey key, JWTClaimsSet claims) {
        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .keyID(key.getKeyID())
                            .type(JOSEObjectType.JWT)
                            .build(),
                    claims);
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** An HTTP answer with its parsed JSON body (null when empty or not JSON). */
    protected record Answer(int status, JsonNode body, HttpResponse<String> raw) {
        public String header(String name) {
            return raw.headers().firstValue(name).orElse(null);
        }
    }

    protected Answer call(String method, String path, User user, Object body) {
        return send(method, path, user == null ? null : token(user), body, "application/json", null);
    }

    protected Answer send(
            String method, String path, String bearer, Object body, String contentType, Map<String, String> headers) {
        try {
            String text = body == null ? null : body instanceof String s ? s : JSON.writeValueAsString(body);
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .timeout(Duration.ofSeconds(30))
                    .method(
                            method,
                            text == null
                                    ? HttpRequest.BodyPublishers.noBody()
                                    : HttpRequest.BodyPublishers.ofString(text));
            if (bearer != null) {
                b.header("Authorization", "Bearer " + bearer);
            }
            if (text != null && contentType != null) {
                b.header("Content-Type", contentType);
            }
            if (headers != null) {
                headers.forEach(b::header);
            }
            HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode node = null;
            if (!r.body().isBlank()) {
                try {
                    node = JSON.readTree(r.body());
                } catch (Exception ignored) {
                    node = null;
                }
            }
            return new Answer(r.statusCode(), node, r);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // Shared setup helpers

    @Autowired
    protected org.springframework.jdbc.core.simple.JdbcClient jdbc;

    protected String mimeTypeId(String value) {
        Answer list = call("GET", "/v1/mimeTypes?size=100", MANAGER, null);
        for (JsonNode m : list.body().path("content")) {
            if (m.path("value").asString().equalsIgnoreCase(value)) {
                return m.path("id").asString();
            }
        }
        Answer created = call("POST", "/v1/mimeTypes", MANAGER, Map.of("value", value, "description", value));
        return created.body().path("id").asString();
    }

    protected String participantTypeId(String value) {
        for (JsonNode t : call("GET", "/v1/participantTypes", MANAGER, null).body()) {
            if (t.path("value").asString().equals(value)) {
                return t.path("id").asString();
            }
        }
        throw new IllegalStateException("no participant type " + value);
    }

    /** Makes sure the participant type has a template with one mandatory PDF document; returns the template. */
    protected JsonNode ensureTemplate(String participantType) {
        for (JsonNode t :
                call("GET", "/v1/onboardingProcedureTemplates", MANAGER, null).body()) {
            if (t.path("participantType").path("value").asString().equals(participantType)) {
                return t;
            }
        }
        Map<String, Object> body = Map.of(
                "participantType",
                Map.of("id", participantTypeId(participantType)),
                "description",
                "Template for " + participantType,
                "documentTemplates",
                List.of(Map.of(
                        "name",
                        "Statute",
                        "description",
                        "Company statute",
                        "mandatory",
                        true,
                        "mimeType",
                        Map.of("id", mimeTypeId("application/pdf")),
                        "type",
                        "UPLOAD")),
                "identityAttributes",
                List.of(Map.of("code", "CONSUMER")),
                "expirationTimeframe",
                30,
                "expirationTimeframeTimeUnit",
                "DAY",
                "applicationInstructions",
                "Upload the statute");
        Answer a = call("POST", "/v1/onboardingProcedureTemplates", MANAGER, body);
        if (a.status() != 201) {
            throw new IllegalStateException("template not created: " + a.raw().body());
        }
        return a.body();
    }

    protected static final byte[] PDF = "%PDF-1.4\n%test\ntrailer<<>>\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    protected JsonNode createRequest(User applicant, String participantType) {
        ensureTemplate(participantType);
        Answer a = call(
                "POST",
                "/tier1/v2/onboardingRequests",
                applicant,
                Map.of(
                        "organization",
                                "Org " + run + " "
                                        + UUID.randomUUID().toString().substring(0, 4),
                        "contactEmail", "org-" + run + "@example.org",
                        "participantType", Map.of("value", participantType)));
        if (a.status() != 201) {
            throw new IllegalStateException(
                    "request not created: " + a.status() + " " + a.raw().body());
        }
        return a.body();
    }

    protected Answer upload(User applicant, String requestId, String slotId, byte[] content) {
        return call(
                "PATCH",
                "/v1/onboardingRequests/" + requestId + "/documents",
                applicant,
                Map.of(
                        "id",
                        slotId,
                        "filename",
                        "doc-" + run + ".pdf",
                        "content",
                        java.util.Base64.getEncoder().encodeToString(content)));
    }

    /** Creates, fills every upload slot with a PDF and submits; returns the request after submit. */
    protected JsonNode submittedRequest(User applicant, String participantType) {
        JsonNode r = createRequest(applicant, participantType);
        String id = r.path("id").asString();
        for (JsonNode d : r.path("documents")) {
            upload(applicant, id, d.path("id").asString(), PDF);
        }
        Answer submitted = call("POST", "/v1/onboardingRequests/" + id + "/submit", applicant, null);
        if (submitted.status() != 200) {
            throw new IllegalStateException("submit failed: " + submitted.raw().body());
        }
        return submitted.body();
    }

    protected String status(String requestId, User viewer) {
        return call("GET", "/v1/onboardingRequests/" + requestId, viewer, null)
                .body()
                .path("status")
                .path("value")
                .asString();
    }

    protected void awaitStatusNot(String requestId, User viewer, String transientStatus) throws InterruptedException {
        for (int i = 0; i < 100 && transientStatus.equals(status(requestId, viewer)); i++) {
            Thread.sleep(100);
        }
    }
}
