package eu.simpl.onboarding.security;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/** Realm roles of decision E1 and the helpers to tell Simpl roles from Keycloak's own default roles. */
public final class Roles {

    public static final String APPLICANT = "APPLICANT";
    public static final String NOTARY = "NOTARY";
    public static final String T2IAA_M = "T2IAA_M";

    private Roles() {}

    /**
     * Keeps the roles that matter to Simpl: drops Keycloak's built-in realm roles.
     *
     * @param realmRoles the roles of the token claim realm_access.roles
     * @return the Simpl roles
     */
    public static Set<String> simplRoles(Collection<String> realmRoles) {
        return realmRoles.stream().filter(r -> !isKeycloakDefault(r)).collect(Collectors.toUnmodifiableSet());
    }

    static boolean isKeycloakDefault(String role) {
        return role.startsWith("default-roles-") || "offline_access".equals(role) || "uma_authorization".equals(role);
    }

    /**
     * Who may create an onboarding request (decision D14): a token with no Simpl role, or with APPLICANT and no other.
     *
     * @param simplRoles the Simpl roles of the caller
     * @return true when the caller may create
     */
    public static boolean mayCreateRequest(Set<String> simplRoles) {
        return simplRoles.isEmpty() || simplRoles.equals(Set.of(APPLICANT));
    }
}
