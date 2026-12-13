package eu.europa.ec.simpl.schemamanager.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import eu.europa.ec.simpl.schemamanager.support.IntegrationTestBase;
import eu.europa.ec.simpl.schemamanager.support.StubServer;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Real signed tokens through the resource server: signature, issuer, expiry, audience and realm roles. */
class JwtValidationIntegrationTest extends IntegrationTestBase {

    private static final String ISSUER = "http://localhost:8293/realms/simpl";
    private static final RSAKey KEY = generate();
    private static final RSAKey OTHER_KEY = generate();

    private static RSAKey generate() {
        try {
            return new RSAKeyGenerator(2048).keyID("test-" + System.nanoTime()).generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @BeforeEach
    void jwks() {
        STUB.on("GET", "/jwks", StubServer.Answer.json(200, new JWKSet(KEY.toPublicJWK()).toString()));
    }

    private static String token(RSAKey key, String issuer, Object audience, List<String> roles, Instant expiry)
            throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("user")
                .claim("aud", audience)
                .claim("realm_access", Map.of("roles", roles))
                .issueTime(new Date())
                .expirationTime(Date.from(expiry))
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(key));
        return "Bearer " + jwt.serialize();
    }

    private static Instant later() {
        return Instant.now().plusSeconds(300);
    }

    @Test
    void validTokenWithRealmRoleIsAccepted() throws Exception {
        mvc.perform(get("/schemas")
                        .header(
                                "Authorization",
                                token(
                                        KEY,
                                        ISSUER,
                                        List.of("schema-manager", "account"),
                                        List.of("GA_SCHEMA_VIEWER"),
                                        later())))
                .andExpect(status().isOk());
        mvc.perform(get("/schemas")
                        .header(
                                "Authorization",
                                token(KEY, ISSUER, "schema-manager", List.of("offline_access"), later())))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidTokensAreRejectedWith401() throws Exception {
        String[] tokens = {
            token(KEY, ISSUER, "other-audience", List.of("GA_SCHEMA_ADMIN"), later()),
            token(KEY, "http://evil.example/realms/simpl", "schema-manager", List.of("GA_SCHEMA_ADMIN"), later()),
            token(
                    KEY,
                    ISSUER,
                    "schema-manager",
                    List.of("GA_SCHEMA_ADMIN"),
                    Instant.now().minusSeconds(600)),
            token(OTHER_KEY, ISSUER, "schema-manager", List.of("GA_SCHEMA_ADMIN"), later()),
            "Bearer not.a.token",
        };
        for (String token : tokens) {
            mvc.perform(get("/schemas").header("Authorization", token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:unauthorized"));
        }
    }
}
