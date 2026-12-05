package eu.simpl.onboarding.web;

import eu.simpl.onboarding.domain.AuthProvider;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The authenticated end user of the current call, read from the validated Keycloak token (D26, E1). */
public record Caller(
        String sub,
        String username,
        String firstName,
        String lastName,
        String email,
        Set<String> simplRoles,
        AuthProvider authProvider) {

    private static final Set<String> KEYCLOAK_DEFAULT_ROLES = Set.of("offline_access", "uma_authorization");

    public boolean has(String role) {
        return simplRoles.contains(role);
    }

    public boolean isNotary() {
        return has(Access.NOTARY);
    }

    public static Caller from(Jwt jwt) {
        return new Caller(
                jwt.getSubject(),
                jwt.getClaimAsString("preferred_username"),
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"),
                jwt.getClaimAsString("email"),
                simplRoles(jwt),
                authProvider(jwt.getClaimAsString("authProvider")));
    }

    /** The current caller; only called on authenticated routes. */
    public static Caller current() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken token) {
            return from(token.getToken());
        }
        throw new ApiException(ProblemType.AUTHENTICATION_REQUIRED, "Authentication required");
    }

    /** Realm roles from realm_access.roles, without the Keycloak default roles. */
    static Set<String> simplRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        Set<String> roles = new TreeSet<>();
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> list) {
            list.stream()
                    .map(String::valueOf)
                    .filter(r -> !KEYCLOAK_DEFAULT_ROLES.contains(r) && !r.startsWith("default-roles-"))
                    .forEach(roles::add);
        }
        return roles;
    }

    static AuthProvider authProvider(String claim) {
        if (claim == null) {
            return AuthProvider.SIMPL_AUTH;
        }
        return List.of(AuthProvider.values()).stream()
                .filter(p -> p.name().equalsIgnoreCase(claim.trim()))
                .findFirst()
                .orElse(AuthProvider.SIMPL_AUTH);
    }
}
