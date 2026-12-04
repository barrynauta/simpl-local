package eu.simpl.onboarding.security;

import eu.simpl.onboarding.domain.AuthProvider;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The caller as read from the validated Keycloak token. */
public record CurrentUser(
        String sub,
        String username,
        String firstName,
        String lastName,
        String email,
        Set<String> roles,
        AuthProvider authProvider) {

    public boolean has(String role) {
        return roles.contains(role);
    }

    public boolean isNotary() {
        return has(Roles.NOTARY);
    }

    /**
     * Reads the caller from the security context.
     *
     * @return the current user
     * @throws IllegalStateException when no token authentication is present (cannot happen behind the filter chain)
     */
    public static CurrentUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken token) {
            return from(token.getToken());
        }
        throw new IllegalStateException("No token authentication");
    }

    public static CurrentUser from(Jwt jwt) {
        return new CurrentUser(
                jwt.getSubject(),
                jwt.getClaimAsString("preferred_username"),
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"),
                jwt.getClaimAsString("email"),
                Roles.simplRoles(realmRoles(jwt)),
                AuthProvider.fromClaim(jwt.getClaim("authProvider")));
    }

    static Collection<String> realmRoles(Jwt jwt) {
        Object realmAccess = jwt.getClaim("realm_access");
        if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
            return roles.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        return List.of();
    }
}
