package eu.europa.ec.simpl.offboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import eu.europa.ec.simpl.offboarding.support.IntegrationTest;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class SecurityIntegrationTest extends IntegrationTest {
    static String signed(UnaryOperator<JWTClaimsSet.Builder> change) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject("op")
                .audience("offboarding-be")
                .issueTime(Date.from(now.minusSeconds(30)))
                .expirationTime(Date.from(now.plusSeconds(600)))
                .claim("realm_access", Map.of("roles", List.of("IATTR_M")));
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build(),
                change.apply(claims).build());
        jwt.sign(new RSASSASigner(KEY));
        return jwt.serialize();
    }

    int status(String token) {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", "[]", "[]", null);
        return call(
                        "GET",
                        "/v1/participants/" + id + "/forcedOffboardingRequests",
                        null,
                        "Authorization",
                        "Bearer " + token)
                .statusCode();
    }

    @Test
    void validatesTokensWithoutClockSkew() throws Exception {
        assertThat(status(signed(c -> c))).isEqualTo(200);
        // expired two seconds ago: the default 60 s skew would accept it, the zero skew does not
        assertThat(status(signed(c -> c.expirationTime(Date.from(Instant.now().minusSeconds(2))))))
                .isEqualTo(401);
        assertThat(status(signed(c -> c.notBeforeTime(Date.from(Instant.now().plusSeconds(5))))))
                .isEqualTo(401);
        assertThat(status(signed(c -> c.issuer("https://other.test")))).isEqualTo(401);
        assertThat(status(signed(c -> c.audience("someone-else")))).isEqualTo(401);
        assertThat(status(signed(c -> c.subject(" ")))).isEqualTo(401);
        assertThat(status(signed(c -> c.claim("realm_access", null)
                        .claim("resource_access", Map.of("offboarding-be", Map.of("roles", List.of("IATTR_M")))))))
                .isEqualTo(200);
    }
}
