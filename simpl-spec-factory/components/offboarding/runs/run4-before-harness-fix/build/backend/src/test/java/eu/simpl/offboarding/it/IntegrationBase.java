package eu.simpl.offboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Key;
import java.security.KeyStore;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** One Spring context, one PostgreSQL container and one WireMock server shared by the integration tests. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class IntegrationBase {

    static final String ISSUER = "http://issuer.test/realms/simpl";
    static final WireMockServer WM = new WireMockServer(WireMockConfiguration.options().dynamicPort());
    static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("offboarding").withUsername("offboarding_owner").withPassword("offboarding_owner")
            .withInitScript("roles.sql");
    static final int MANAGEMENT_PORT;
    static final RSAKey KEY;
    static final Path PEM_DIR;
    static final HttpClient HTTP = HttpClient.newHttpClient();

    static {
        try {
            WM.start();
            PG.start();
            try (ServerSocket socket = new ServerSocket(0)) {
                MANAGEMENT_PORT = socket.getLocalPort();
            }
            KEY = new RSAKeyGenerator(2048).keyID("k1").generate();
            WM.stubFor(get("/jwks").willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                    .withBody(new JWKSet(KEY.toPublicJWK()).toString())));
            WM.stubFor(post("/token").willReturn(aResponse().withStatus(200).withBody("{\"access_token\":\"svc\",\"expires_in\":300}")));
            WM.stubFor(patch(urlPathMatching("/idp/credentials/.*")).willReturn(aResponse().withStatus(200)));
            WM.stubFor(get(urlPathMatching("/idp/credentials/.*")).willReturn(aResponse().withStatus(200).withBody("{\"status\":\"SUSPENDED\"}")));
            WM.stubFor(get(urlPathMatching("/ur/users/.*")).willReturn(aResponse().withStatus(200).withBody("{\"id\":\"x\",\"enabled\":true,\"federated\":false}")));
            WM.stubFor(put(urlPathMatching("/ur/users/.*")).willReturn(aResponse().withStatus(200)));
            PEM_DIR = Files.createTempDirectory("offb-pem");
            writePem(PEM_DIR);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @MockitoBean
    KafkaTemplate<String, String> kafka;

    @LocalServerPort
    int port;

    @Value("${management.server.port}")
    int managementPort;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        String wm = "http://localhost:" + WM.port();
        r.add("spring.datasource.url", PG::getJdbcUrl);
        r.add("spring.datasource.username", () -> "offboarding");
        r.add("spring.datasource.password", () -> "offboarding");
        r.add("spring.flyway.url", PG::getJdbcUrl);
        r.add("spring.flyway.user", () -> "offboarding_owner");
        r.add("spring.flyway.password", () -> "offboarding_owner");
        r.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> wm + "/jwks");
        r.add("offboarding.issuer", () -> ISSUER);
        r.add("offboarding.audience", () -> "offboarding-be");
        r.add("offboarding.idp-base-url", () -> wm + "/idp");
        r.add("offboarding.catalogue-base-url", () -> wm + "/cat");
        r.add("offboarding.onboarding-base-url", () -> wm + "/onb");
        r.add("offboarding.usersroles-base-url", () -> wm + "/ur");
        r.add("offboarding.token-url", () -> wm + "/token");
        r.add("offboarding.retry-waits", () -> "PT0.02S,PT0.02S");
        r.add("offboarding.data-space-name", () -> "Test Data Space");
        r.add("offboarding.authority-name", () -> "Test Authority");
        r.add("offboarding.authority-contact", () -> "authority@test.example");
        r.add("offboarding.test-clock", () -> "true");
        r.add("offboarding.expiry-job-interval", () -> "PT1H");
        r.add("offboarding.recovery-job-interval", () -> "PT1H");
        r.add("offboarding.outbox-relay-interval", () -> "PT1H");
        r.add("offboarding.retention-job-interval", () -> "PT1H");
        r.add("management.server.port", () -> String.valueOf(MANAGEMENT_PORT));
        r.add("spring.ssl.bundle.pem.agents.keystore.certificate", () -> PEM_DIR.resolve("c.crt").toUri().toString());
        r.add("spring.ssl.bundle.pem.agents.keystore.private-key", () -> PEM_DIR.resolve("c.key").toUri().toString());
        r.add("spring.ssl.bundle.pem.agents.truststore.certificate", () -> PEM_DIR.resolve("c.crt").toUri().toString());
    }

    private static void writePem(Path dir) throws Exception {
        Path p12 = dir.resolve("ks.p12");
        String keytool = Path.of(System.getProperty("java.home"), "bin", "keytool").toString();
        run(keytool, "-genkeypair", "-alias", "a", "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=localhost", "-validity", "3",
                "-keystore", p12.toString(), "-storepass", "changeit", "-storetype", "PKCS12");
        Path cert = dir.resolve("c.crt");
        run(keytool, "-exportcert", "-rfc", "-alias", "a", "-keystore", p12.toString(), "-storepass", "changeit", "-file", cert.toString());
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (var in = Files.newInputStream(p12)) {
            ks.load(in, "changeit".toCharArray());
        }
        Key key = ks.getKey("a", "changeit".toCharArray());
        String pem = "-----BEGIN PRIVATE KEY-----\n" + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(key.getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        Files.writeString(dir.resolve("c.key"), pem);
    }

    private static void run(String... command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        process.getInputStream().readAllBytes();
        if (process.waitFor() != 0) {
            throw new IOException("Command failed: " + String.join(" ", command));
        }
    }

    // ---- tokens

    static String token(String subject, List<String> roles) {
        return token(subject, roles, "offboarding-be", new Date(System.currentTimeMillis() + 600_000), ISSUER);
    }

    static String token(String subject, List<String> roles, String audience, Date expiry, String issuer) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(issuer).subject(subject).audience(audience)
                    .expirationTime(expiry).issueTime(new Date())
                    .claim("realm_access", Map.of("roles", roles)).build();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(KEY));
            return jwt.serialize();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static String operator(String subject) {
        return token(subject, List.of("IATTR_M"));
    }

    // ---- HTTP

    record Reply(int status, String body, java.net.http.HttpHeaders headers) {
        tools.jackson.databind.JsonNode json() {
            return eu.simpl.offboarding.observability.Json.parse(body);
        }

        String header(String name) {
            return headers.firstValue(name).orElse(null);
        }
    }

    Reply send(String method, String path, String token, String contentType, String body) {
        return exchange("http://localhost:" + port + path, method, token, contentType, body);
    }

    Reply management(String method, String path, String body) {
        return exchange("http://localhost:" + managementPort + path, method, null, body == null ? null : "application/json", body);
    }

    private static Reply exchange(String url, String method, String token, String contentType, String body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url));
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        try {
            HttpResponse<String> response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Reply(response.statusCode(), response.body(), response.headers());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    Reply postJson(String path, String token, String body) {
        return send("POST", path, token, "application/json", body);
    }

    static String reasonBody() {
        return "{\"reason\":\"The participant asked to leave the data space\"}";
    }

    // ---- neighbour stubs

    /**
     * Stubs a participant without agents. held: it holds a credential (checks cannot be NOT_APPLICABLE);
     * catalogueActive: count of active resource descriptions, or -1 for an error answer.
     */
    static UUID participant(boolean held, int catalogueActive) {
        UUID id = UUID.randomUUID();
        String base = "/idp/participants/" + id;
        WM.stubFor(get(base).willReturn(aResponse().withStatus(200).withBody(
                "{\"organization\":\"Acme\",\"applicantEmail\":\"a@acme.example\",\"isAuthority\":false,\"status\":\"ACTIVE\",\"participantRoles\":[\"PROVIDER\"],\"agents\":[]}")));
        WM.stubFor(get(urlPathEqualTo(base + "/credentials")).willReturn(aResponse().withStatus(200).withBody(
                held ? "{\"items\":[{\"credentialId\":\"cred-" + id + "\"}]}" : "{\"items\":[]}")));
        WM.stubFor(put(base + "/status").willReturn(aResponse().withStatus(200)));
        WM.stubFor(get(base + "/status").willReturn(aResponse().withStatus(200).withBody("{\"status\":\"OFFBOARDING\"}")));
        WM.stubFor(get("/cat/participants/" + id + "/activeResourceDescriptionSummary").willReturn(catalogueActive < 0
                ? aResponse().withStatus(500)
                : aResponse().withStatus(200).withBody("{\"participantId\":\"" + id + "\",\"active\":" + catalogueActive + ",\"countedAt\":\"2026-01-01T00:00:00Z\"}")));
        WM.stubFor(get("/onb/participants/" + id + "/tier1Users").willReturn(aResponse().withStatus(200).withBody("{\"userIds\":[\"user-" + id + "\"]}")));
        return id;
    }

    static void unused() {
        WM.stubFor(delete(urlEqualTo("/never")).willReturn(aResponse().withStatus(200)));
    }
}
