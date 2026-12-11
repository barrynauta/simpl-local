package eu.simpl.offboarding.support;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

/**
 * Validates the operator's bearer token itself (D26 style, ARCH-31): signature from the realm's JWKS, issuer,
 * audience, expiry with zero clock skew (D122). IATTR_M from realm_access or the offboarding-be client (E114).
 */
@Component
public class TokenValidator {
  public static final String ROLE = "IATTR_M";
  private final NimbusJwtDecoder decoder;
  private final String clientId;

  @org.springframework.beans.factory.annotation.Autowired
  public TokenValidator(Settings s) {
    this(NimbusJwtDecoder.withJwkSetUri(s.jwkSetUri).build(), s.jwtIssuer, s.audience, s.clientId);
  }

  TokenValidator(NimbusJwtDecoder decoder, String issuer, String audience, String clientId) {
    this.decoder = decoder;
    this.clientId = clientId;
    OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
        new JwtTimestampValidator(Duration.ZERO),
        new JwtIssuerValidator(issuer),
        new JwtClaimValidator<Object>("aud", aud -> aud instanceof Collection<?> c ? c.contains(audience)
            : audience.equals(aud)));
    decoder.setJwtValidator(validator);
  }

  /** Returns the caller, or null when the token is missing or invalid. */
  public Caller validate(String authorization) {
    if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
      return null;
    }
    String token = authorization.substring(7).trim();
    if (token.isEmpty()) {
      return null;
    }
    try {
      Jwt jwt = decoder.decode(token);
      String sub = jwt.getSubject();
      if (sub == null || sub.isBlank()) {
        sub = jwt.getClaimAsString("preferred_username");
      }
      return new Caller(sub == null ? "unknown" : sub, holdsRole(jwt.getClaims(), clientId), token);
    } catch (JwtException | IllegalArgumentException e) {
      return null;
    }
  }

  static boolean holdsRole(Map<String, Object> claims, String clientId) {
    if (rolesOf(claims.get("realm_access")).contains(ROLE)) {
      return true;
    }
    if (claims.get("resource_access") instanceof Map<?, ?> ra) {
      return rolesOf(ra.get(clientId)).contains(ROLE);
    }
    return false;
  }

  private static List<?> rolesOf(Object access) {
    if (access instanceof Map<?, ?> m && m.get("roles") instanceof List<?> roles) {
      return roles;
    }
    return List.of();
  }
}
