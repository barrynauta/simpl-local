package eu.simpl.contract.common.security;

import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Validates Keycloak access tokens with Spring Security's Nimbus decoder (REUSE-01): signature from the
 * realm JWKS, issuer, audience and expiry, on every call (OWT-A07). Roles from realm_access.roles (E2).
 */
public class JwtTokenAuthenticator implements TokenAuthenticator {

    private static final Logger LOG = LoggerFactory.getLogger(JwtTokenAuthenticator.class);

    private final JwtDecoder decoder;

    public JwtTokenAuthenticator(JwtDecoder decoder) {
        this.decoder = decoder;
    }

    public static JwtTokenAuthenticator forRealm(String jwksUri, String issuer, String audience) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwksUri).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),
                new JwtIssuerValidator(issuer),
                new JwtClaimValidator<Collection<String>>("aud", aud -> aud != null && aud.contains(audience))));
        return new JwtTokenAuthenticator(decoder);
    }

    @Override
    public Optional<Caller> authenticate(String bearerToken) {
        if (bearerToken == null || bearerToken.isBlank()) {
            return Optional.empty();
        }
        try {
            Jwt jwt = decoder.decode(bearerToken);
            return Optional.of(Caller.user(roles(jwt)));
        } catch (JwtException | IllegalArgumentException e) {
            LOG.atDebug().addKeyValue("reason", e.getClass().getSimpleName()).log("token refused");
            return Optional.empty();
        }
    }

    static Set<String> roles(Jwt jwt) {
        Object realmAccess = jwt.getClaims().get("realm_access");
        Set<String> roles = new HashSet<>();
        if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof List<?> list) {
            list.forEach(role -> roles.add(String.valueOf(role)));
        }
        return roles;
    }
}
