package eu.europa.ec.simpl.schemamanager.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** Signs test tokens shaped like Keycloak's: realm_access.roles, preferred_username, aud. */
public final class Tokens {

    public static final String ISSUER = "http://issuer.test/realms/simpl";
    public static final String AUDIENCE = "schema-manager";

    private static final RSAKey KEY = generate();
    private static final RSAKey OTHER_KEY = generate();

    private Tokens() {}

    private static RSAKey generate() {
        try {
            return new RSAKeyGenerator(2048).keyID("test-" + System.nanoTime()).generate();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    /** @return the public JWKS JSON */
    public static String jwks() {
        return new JWKSet(KEY.toPublicJWK()).toString();
    }

    public static String admin() {
        return token("ga-admin", List.of("GA_SCHEMA_ADMIN"));
    }

    public static String viewer() {
        return token("ga-viewer", List.of("GA_SCHEMA_VIEWER"));
    }

    public static String noRole() {
        return token("ga-norole", List.of("offline_access"));
    }

    public static String token(String user, List<String> roles) {
        return sign(KEY, claims(user, roles, ISSUER, AUDIENCE, Instant.now().plusSeconds(300)));
    }

    public static String expired() {
        return sign(
                KEY,
                claims(
                        "ga-admin",
                        List.of("GA_SCHEMA_ADMIN"),
                        ISSUER,
                        AUDIENCE,
                        Instant.now().minusSeconds(600)));
    }

    public static String wrongAudience() {
        return sign(
                KEY,
                claims(
                        "ga-admin",
                        List.of("GA_SCHEMA_ADMIN"),
                        ISSUER,
                        "account",
                        Instant.now().plusSeconds(300)));
    }

    public static String wrongIssuer() {
        return sign(
                KEY,
                claims(
                        "ga-admin",
                        List.of("GA_SCHEMA_ADMIN"),
                        "http://evil/realms/simpl",
                        AUDIENCE,
                        Instant.now().plusSeconds(300)));
    }

    public static String wrongKey() {
        return sign(
                OTHER_KEY,
                claims(
                        "ga-admin",
                        List.of("GA_SCHEMA_ADMIN"),
                        ISSUER,
                        AUDIENCE,
                        Instant.now().plusSeconds(300)));
    }

    private static JWTClaimsSet claims(String user, List<String> roles, String issuer, String audience, Instant exp) {
        return new JWTClaimsSet.Builder()
                .issuer(issuer)
                .audience(audience)
                .subject("id-" + user)
                .claim("preferred_username", user)
                .claim("realm_access", Map.of("roles", roles))
                .issueTime(Date.from(exp.minusSeconds(900)))
                .expirationTime(Date.from(exp))
                .build();
    }

    private static String sign(RSAKey key, JWTClaimsSet claims) {
        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .keyID(key.getKeyID())
                            .build(),
                    claims);
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }
}
