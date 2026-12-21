package eu.simpl.contract.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SecurityTest {

    private static HttpServer server;
    private static RSAKey key;
    private static RSAKey otherKey;
    private static String jwks;

    @BeforeAll
    static void start() throws Exception {
        key = new RSAKeyGenerator(2048).keyID("k1").generate();
        otherKey = new RSAKeyGenerator(2048).keyID("k1").generate();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        byte[] body = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        server.createContext("/certs", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        jwks = "http://127.0.0.1:" + server.getAddress().getPort() + "/certs";
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    private static String token(RSAKey signer, String issuer, Object aud, Instant exp, Object roles) throws Exception {
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("u1")
                .issueTime(Date.from(Instant.now().minusSeconds(5)))
                .expirationTime(Date.from(exp));
        if (aud instanceof String s) {
            claims.audience(s);
        } else if (aud instanceof List<?> list) {
            claims.audience(list.stream().map(String::valueOf).toList());
        }
        if (roles != null) {
            claims.claim("realm_access", Map.of("roles", roles));
        }
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("k1").build(), claims.build());
        jwt.sign(new RSASSASigner(signer));
        return jwt.serialize();
    }

    @Test
    void validTokenGivesRoles() throws Exception {
        JwtTokenAuthenticator auth = JwtTokenAuthenticator.forRealm(jwks, "http://kc/realms/simpl", "contract-manager");
        String good = token(
                key,
                "http://kc/realms/simpl",
                List.of("contract-manager", "account"),
                Instant.now().plusSeconds(60),
                List.of("CONTRACT_WRITE"));
        Caller caller = auth.authenticate(good).orElseThrow();
        assertThat(caller.isUser()).isTrue();
        assertThat(caller.canWrite()).isTrue();
        assertThat(caller.canRead()).isTrue();
    }

    @Test
    void invalidTokensAreRefused() throws Exception {
        JwtTokenAuthenticator auth = JwtTokenAuthenticator.forRealm(jwks, "http://kc/realms/simpl", "contract-manager");
        Instant later = Instant.now().plusSeconds(60);
        assertThat(auth.authenticate(token(key, "http://other", "contract-manager", later, List.of())))
                .isEmpty();
        assertThat(auth.authenticate(token(key, "http://kc/realms/simpl", "account", later, List.of())))
                .isEmpty();
        assertThat(auth.authenticate(token(key, "http://kc/realms/simpl", null, later, List.of())))
                .isEmpty();
        assertThat(auth.authenticate(token(
                        key,
                        "http://kc/realms/simpl",
                        "contract-manager",
                        Instant.now().minusSeconds(1),
                        null)))
                .isEmpty();
        assertThat(auth.authenticate(token(otherKey, "http://kc/realms/simpl", "contract-manager", later, null)))
                .isEmpty();
        assertThat(auth.authenticate("not.a.token")).isEmpty();
        assertThat(auth.authenticate("")).isEmpty();
        assertThat(auth.authenticate(null)).isEmpty();
        Caller noRoles = auth.authenticate(token(key, "http://kc/realms/simpl", "contract-manager", later, "x"))
                .orElseThrow();
        assertThat(noRoles.roles()).isEmpty();
    }

    @Test
    void callerRoles() {
        assertThat(Caller.user(Set.of(Caller.CONTRACT_READ)).canRead()).isTrue();
        assertThat(Caller.user(Set.of(Caller.CONTRACT_READ)).canWrite()).isFalse();
        assertThat(Caller.user(null).canRead()).isFalse();
        assertThat(Caller.apiKey("CONNECTOR").canRead()).isFalse();
        assertThat(Caller.apiKey("CONNECTOR").canWrite()).isFalse();
        assertThat(Caller.apiKey("CONNECTOR").isUser()).isFalse();
        assertThat(Caller.apiKey("CONNECTOR").keyName()).isEqualTo("CONNECTOR");
    }

    @Test
    void apiKeyRegistry() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("A", "alpha");
        keys.put("B", "beta");
        keys.put("C", "");
        keys.put("D", null);
        ApiKeyRegistry registry = new ApiKeyRegistry(keys);
        assertThat(registry.nameOf("alpha")).contains("A");
        assertThat(registry.nameOf("beta")).contains("B");
        assertThat(registry.nameOf("gamma")).isEmpty();
        assertThat(registry.nameOf("")).isEmpty();
        assertThat(registry.nameOf(null)).isEmpty();
        assertThat(registry.contains("alpha")).isTrue();
        assertThat(registry.contains("x")).isFalse();
        Map<String, String> dup = new LinkedHashMap<>();
        dup.put("A", "same");
        dup.put("B", "same");
        assertThatThrownBy(() -> new ApiKeyRegistry(dup)).isInstanceOf(IllegalArgumentException.class);
    }
}
