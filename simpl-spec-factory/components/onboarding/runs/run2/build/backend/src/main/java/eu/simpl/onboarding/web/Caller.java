package eu.simpl.onboarding.web;

import eu.simpl.onboarding.domain.Enums.AuthProvider;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The authenticated end user of a call, read from the validated Keycloak token (D26, D14). */
public record Caller(String sub, String username, String firstName, String lastName, String email,
                     Set<String> roles, AuthProvider authProvider) {

    public static final String APPLICANT = "APPLICANT";
    public static final String NOTARY = "NOTARY";
    public static final String MANAGER = "T2IAA_M";

    /** Keycloak default roles that are not Simpl roles (D14). */
    private static final Set<String> NON_SIMPL_ROLES = Set.of("offline_access", "uma_authorization");

    public boolean has(String role) {
        return roles.contains(role);
    }

    public boolean isNotary() {
        return has(NOTARY);
    }

    public boolean isApplicant() {
        return has(APPLICANT);
    }

    /** The realm roles that count as Simpl roles: every role except the Keycloak defaults. */
    public Set<String> simplRoles() {
        return simplRoles(roles);
    }

    public static Set<String> simplRoles(Collection<String> roles) {
        return roles.stream()
                .filter(r -> !NON_SIMPL_ROLES.contains(r) && !r.startsWith("default-roles-"))
                .collect(Collectors.toUnmodifiableSet());
    }

    public static Set<String> rolesOf(Jwt jwt) {
        Object realmAccess = jwt.getClaims().get("realm_access");
        if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof List<?> list) {
            return list.stream().map(String::valueOf).collect(Collectors.toUnmodifiableSet());
        }
        return Set.of();
    }

    public static Caller of(Jwt jwt) {
        String provider = jwt.getClaimAsString("authProvider");
        AuthProvider ap = AuthProvider.SIMPL_AUTH;
        if (provider != null) {
            for (AuthProvider p : AuthProvider.values()) {
                if (p.name().equalsIgnoreCase(provider)) {
                    ap = p;
                }
            }
        }
        return new Caller(jwt.getSubject(), jwt.getClaimAsString("preferred_username"),
                jwt.getClaimAsString("given_name"), jwt.getClaimAsString("family_name"),
                jwt.getClaimAsString("email"), rolesOf(jwt), ap);
    }

    /** The caller of the current request; only called on authenticated routes. */
    public static Caller current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken token) {
            return of(token.getToken());
        }
        throw new ApiException(ProblemType.AUTHENTICATION_REQUIRED, "Authentication required");
    }
}
