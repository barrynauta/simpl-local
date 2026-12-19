package eu.simpl.contract.common.testing;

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

/** Signs test access tokens the way Keycloak does (RS256, realm_access.roles) and publishes the JWKS. */
public final class Jwts {
    public static final String ISSUER = "http://issuer.test/realms/simpl";
    public static final String AUDIENCE = "contract-manager";
    private static final RSAKey KEY;
    private static final RSAKey OTHER;

    static {
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test-key").generate();
            OTHER = new RSAKeyGenerator(2048).keyID("test-key").generate();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private Jwts() {}

    public static String jwks() {
        return new JWKSet(KEY.toPublicJWK()).toString();
    }

    public static String token(String user, String... roles) {
        return sign(KEY, ISSUER, AUDIENCE, Instant.now().plusSeconds(300), user, roles);
    }

    public static String expired(String user, String... roles) {
        return sign(KEY, ISSUER, AUDIENCE, Instant.now().minusSeconds(5), user, roles);
    }

    public static String wrongIssuer(String user, String... roles) {
        return sign(
                KEY, "http://other.test/realms/simpl", AUDIENCE, Instant.now().plusSeconds(300), user, roles);
    }

    public static String wrongAudience(String user, String... roles) {
        return sign(KEY, ISSUER, "someone-else", Instant.now().plusSeconds(300), user, roles);
    }

    public static String wrongKey(String user, String... roles) {
        return sign(OTHER, ISSUER, AUDIENCE, Instant.now().plusSeconds(300), user, roles);
    }

    static String sign(RSAKey key, String issuer, String audience, Instant exp, String user, String... roles) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .issuer(issuer)
                    .subject(user)
                    .audience(List.of(audience, "account"))
                    .issueTime(Date.from(Instant.now().minusSeconds(10)))
                    .expirationTime(Date.from(exp))
                    .claim("realm_access", Map.of("roles", List.of(roles)))
                    .build();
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
