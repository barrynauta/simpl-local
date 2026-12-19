package eu.simpl.contract.common.security;

import java.time.Duration;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Validates a Keycloak access token: signature from the realm JWKS, issuer, audience and expiry (D26, OWT-A07). The
 * token handling is Spring Security's (REUSE-01); this class only configures it and reads realm roles.
 */
public class TokenVerifier {
    private final JwtDecoder decoder;

    public TokenVerifier(JwtDecoder decoder) {
        this.decoder = decoder;
    }

    public static TokenVerifier create(String jwkSetUri, String issuer, String audience) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> audienceCheck = jwt -> {
            List<String> aud = jwt.getAudience();
            return aud != null && aud.contains(audience)
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "audience", null));
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(issuer), audienceCheck));
        return new TokenVerifier(decoder);
    }

    /** The caller of a valid token, or null. */
    public Caller verify(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            return new Caller(Auth.BEARER, null, jwt.getSubject(), roles(jwt));
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    static Set<String> roles(Jwt jwt) {
        Set<String> roles = new LinkedHashSet<>();
        Object realm = jwt.getClaims().get("realm_access");
        if (realm instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> list) {
            for (Object r : list) {
                roles.add(String.valueOf(r));
            }
        }
        return roles;
    }
}
