package eu.europa.ec.simpl.offboarding;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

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
import eu.europa.ec.simpl.offboarding.client.SimplHttpClientAdapter;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * Boots the whole service against a real PostgreSQL (E125, Testcontainers) and WireMock for the neighbours and the
 * Keycloak token and JWKS endpoints. Tokens are signed with a key generated per run. The agents are a mock.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTestBase {

    public static final String ISSUER = "http://issuer.test/realms/simpl";
    public static final int MANAGEMENT_PORT = freePort();

    @SuppressWarnings("resource")
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse(
                            "postgres:16-alpine@sha256:38fc304aa5b136f221507ef048367b45c83eb46f171b72bb944de128966a79d6")
                    .asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("offboarding")
            .withCopyFileToContainer(
                    MountableFile.forClasspathResource("init-roles.sql"), "/docker-entrypoint-initdb.d/00-roles.sql");

    public static final WireMockServer NEIGHBOURS =
            new WireMockServer(WireMockConfiguration.options().dynamicPort());
    static final RSAKey KEY;

    static {
        POSTGRES.start();
        NEIGHBOURS.start();
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test").generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @MockitoBean
    protected SimplHttpClientAdapter agents;

    @MockitoBean(name = "agentHttpClient")
    protected CloseableHttpClient agentHttpClient;

    @Autowired
    protected JdbcTemplate jdbc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        String base = NEIGHBOURS.baseUrl();
        r.add("OFFBOARDING_DB_URL", POSTGRES::getJdbcUrl);
        r.add("OFFBOARDING_DB_PASSWORD", () -> "app-test-pw");
        r.add("OFFBOARDING_DB_OWNER_PASSWORD", () -> "owner-test-pw");
        r.add("OFFBOARDING_DB_RETENTION_PASSWORD", () -> "retention-test-pw");
        r.add("OFFBOARDING_MANAGEMENT_PORT", () -> MANAGEMENT_PORT);
        r.add("OFFBOARDING_ISSUER", () -> ISSUER);
        r.add("OFFBOARDING_JWK_SET_URI", () -> base + "/jwks");
        r.add("OFFBOARDING_TOKEN_URI", () -> base + "/token");
        r.add("OFFBOARDING_CLIENT_SECRET", () -> "client-test-secret");
        r.add("OFFBOARDING_DATA_SPACE_NAME", () -> "Example Health Data Space");
        r.add("OFFBOARDING_AUTHORITY_NAME", () -> "Example Governance Authority");
        r.add("OFFBOARDING_AUTHORITY_CONTACT", () -> "support@ga.example");
        r.add("OFFBOARDING_IDP_URL", () -> base + "/idp/tier1/v2");
        r.add("OFFBOARDING_CATALOGUE_URL", () -> base + "/catalogue/v1");
        r.add("OFFBOARDING_ONBOARDING_URL", () -> base + "/onboarding/v1");
        r.add("OFFBOARDING_USERSROLES_URL", () -> base + "/usersroles");
        r.add("OFFBOARDING_AGENT_SUFFIXES", () -> ".example");
        r.add("OFFBOARDING_KAFKA_BOOTSTRAP", () -> "127.0.0.1:1");
        r.add("OFFBOARDING_TEST_CLOCK", () -> "true");
        r.add("OFFBOARDING_RETRY_WAITS", () -> "PT0.01S,PT0.02S");
        r.add("OFFBOARDING_CALL_TIMEOUT", () -> "PT2S");
        r.add("OFFBOARDING_JOB_INTERVAL", () -> "PT1H");
        r.add("OFFBOARDING_RELAY_INTERVAL", () -> "PT1H");
        r.add("spring.kafka.producer.properties.max.block.ms", () -> "500");
    }

    @BeforeEach
    void baseStubs() {
        NEIGHBOURS.resetAll();
        NEIGHBOURS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/jwks"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(new JWKSet(KEY.toPublicJWK()).toString())));
        NEIGHBOURS.stubFor(post(urlPathEqualTo("/token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"access_token\":\"service-token\",\"token_type\":\"Bearer\",\"expires_in\":300,"
                                + "\"issued_token_type\":\"urn:ietf:params:oauth:token-type:access_token\"}")));
    }

    /** A token of the operator with the given realm roles. */
    public static String token(String subject, List<String> roles) {
        return token(subject, roles, "offboarding-be", ISSUER, Instant.now().plusSeconds(300));
    }

    public static String token(String subject, List<String> roles, String audience, String issuer, Instant expiry) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(subject)
                    .issuer(issuer)
                    .audience(audience)
                    .issueTime(new Date())
                    .expirationTime(Date.from(expiry))
                    .claim("realm_access", Map.of("roles", roles))
                    .build();
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(), claims);
            jwt.sign(new RSASSASigner(KEY));
            return jwt.serialize();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static int freePort() {
        try (java.net.ServerSocket s = new java.net.ServerSocket(0)) {
            return s.getLocalPort();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
