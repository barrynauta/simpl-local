package eu.simpl.onboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import com.github.tomakehurst.wiremock.client.WireMock;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.github.tomakehurst.wiremock.WireMockServer;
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
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts the application against a real PostgreSQL (Testcontainers) and an in-process WireMock that loads the same
 * stub mappings as the stack (../stubs) and serves the JWKS of a test signing key. Calls go over real HTTP with real
 * signed tokens, so the security chain, the route table and the problem writer are part of every test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class IntegrationBase {

    static final String ISSUER = "http://issuer.test/realms/simpl";
    static final JsonMapper JSON = JsonMapper.builder().build();
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgres:16-alpine@sha256:f2f98726820d0342055351c6e9d36e705f5bfffb3dd53ff556325114b08afb6d")
                    .asCompatibleSubstituteFor("postgres"));
    static final WireMockServer STUBS;
    static final RSAKey KEY;
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    static {
        POSTGRES.start();
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test").generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        Path stubs = Path.of("..", "stubs").toAbsolutePath().normalize();
        STUBS = new WireMockServer(options().dynamicPort().dynamicHttpsPort()
                .keystorePath(stubs.resolve("certs/wiremock-keystore.p12").toString())
                .keystoreType("PKCS12").keystorePassword("changeit").keyManagerPassword("changeit")
                .usingFilesUnderDirectory(stubs.toString()));
        STUBS.start();
        STUBS.stubFor(WireMock.get(urlPathEqualTo("/realms/simpl/protocol/openid-connect/certs"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json")
                        .withBody(new JWKSet(KEY.toPublicJWK()).toString())));
        STUBS.stubFor(post(urlPathEqualTo("/realms/simpl/protocol/openid-connect/token"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json")
                        .withBody("{\"access_token\":\"admin\",\"token_type\":\"Bearer\",\"expires_in\":300}")));
        STUBS.stubFor(any(urlPathMatching("/admin/realms/simpl/.*")).willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(WireMock.get(urlPathMatching("/admin/realms/simpl/.*")).willReturn(aResponse()
                .withHeader("Content-Type", "application/json").withBody("[]")));
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        String stubs = "http://localhost:" + STUBS.port();
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        r.add("spring.security.oauth2.client.provider.keycloak.token-uri", () -> stubs + "/realms/simpl/protocol/openid-connect/token");
        r.add("spring.security.oauth2.client.registration.keycloak-admin.client-secret", () -> "secret");
        r.add("spring.mail.port", () -> "1");
        // A fixed free port: the management security chain matches on the configured port number.
        int management = freePort();
        r.add("management.server.port", () -> management);
        r.add("onboarding.jwt.issuer", () -> ISSUER);
        r.add("onboarding.jwt.jwk-set-uri", () -> stubs + "/realms/simpl/protocol/openid-connect/certs");
        r.add("onboarding.keycloak.admin-base-url", () -> stubs + "/admin/realms/simpl");
        r.add("onboarding.endpoints.idp", () -> stubs + "/idp");
        r.add("onboarding.endpoints.sap", () -> stubs + "/sap");
        r.add("onboarding.endpoints.users-roles", () -> stubs + "/usersroles");
        r.add("onboarding.endpoints.tier1-auth", () -> stubs + "/t1auth");
        r.add("onboarding.validation-allowed-hosts", () -> "localhost");
        r.add("onboarding.eidas-trust-list", () -> Path.of("..", "stubs", "certs", "eidas-tl-ca.pem").toAbsolutePath().toString());
    }

    static int freePort() {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @AfterAll
    static void resetRequests() {
        STUBS.resetRequests();
    }

    @LocalServerPort
    int port;

    static String validationUri(String path) {
        return "https://localhost:" + STUBS.httpsPort() + "/validation" + path;
    }

    /** A token as Keycloak would issue it for the onboarding-be audience. */
    static String token(String username, String provider, String... roles) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .issuer(ISSUER).audience(List.of("onboarding-be", "account"))
                    .subject(UUID.nameUUIDFromBytes(username.getBytes()).toString())
                    .issueTime(new Date()).expirationTime(Date.from(Instant.now().plusSeconds(600)))
                    .claim("preferred_username", username).claim("given_name", "Given")
                    .claim("family_name", username).claim("email", username + "@onboarding.test")
                    .claim("authProvider", provider)
                    .claim("realm_access", Map.of("roles", List.of(roles)))
                    .build();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(KEY));
            return jwt.serialize();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static String applicant(String name) {
        return token(name, "SIMPL_AUTH", "APPLICANT", "offline_access");
    }

    static final String MANAGER = token("manager-it", "SIMPL_AUTH", "T2IAA_M");
    static final String NOTARY = token("notary-it", "SIMPL_AUTH", "NOTARY");

    record Res(int status, JsonNode body, String raw, HttpResponse<String> response) {
        String detail() {
            return body == null ? null : body.path("detail").asString();
        }

        String type() {
            return body == null ? null : body.path("type").asString();
        }
    }

    Res call(String method, String path, String token, Object body) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .timeout(Duration.ofSeconds(30)).header("Accept", "application/json");
            if (token != null) {
                b.header("Authorization", "Bearer " + token);
            }
            if (body != null) {
                String s = body instanceof String str ? str : JSON.writeValueAsString(body);
                b.header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(s));
            } else {
                b.method(method, HttpRequest.BodyPublishers.noBody());
            }
            HttpResponse<String> res = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode node = null;
            if (!res.body().isEmpty() && res.body().trim().matches("^[\\[{].*")) {
                node = JSON.readTree(res.body());
            }
            return new Res(res.statusCode(), node, res.body(), res);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    Res get(String path, String token) {
        return call("GET", path, token, null);
    }

    /** Polls a request until it leaves EVALUATING (or the timeout ends). */
    JsonNode awaitEvaluation(String id, String token) throws InterruptedException {
        JsonNode r = null;
        for (int i = 0; i < 100; i++) {
            r = get("/v1/onboardingRequests/" + id, token).body();
            if (!"EVALUATING".equals(r.path("status").path("value").asString())) {
                return r;
            }
            Thread.sleep(100);
        }
        return r;
    }
}
