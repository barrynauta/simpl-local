package eu.europa.ec.simpl.onboarding.security;

import java.util.Set;

/**
 * The caller of one request, decoded from the bearer token the Tier 1 gateway forwards (E2: the gateway validates the
 * token and the roles; the component only reads the claims).
 *
 * @param sub Keycloak subject, the owner key of a request (D6)
 * @param username preferred_username, used as comment author (D77)
 * @param roles roles from the client-roles claim, or realm_access.roles when absent
 * @param idp identity provider alias of the login; "eidas" for an eIDAS login (D24)
 * @param realm the Keycloak realm, from the issuer
 * @param token the raw bearer token, forwarded to the eIDAS userinfo call
 */
public record Caller(
        String sub,
        String username,
        String firstName,
        String lastName,
        String email,
        Set<String> roles,
        String idp,
        String realm,
        String token) {

    public static final String APPLICANT = "APPLICANT";
    public static final String NOTARY = "NOTARY";
    public static final String MANAGER = "T2IAA_M";

    public boolean isApplicant() {
        return roles.contains(APPLICANT);
    }

    public boolean isNotary() {
        return roles.contains(NOTARY);
    }

    public boolean isManager() {
        return roles.contains(MANAGER);
    }

    public boolean isEidasLogin() {
        return idp != null && idp.equalsIgnoreCase("eidas");
    }

    /** The auth provider value of the published UserSessionData enum. */
    public String authProvider() {
        return isEidasLogin() ? "EIDAS" : "SIMPL_AUTH";
    }

    /** Name for the business log: the username, else the subject. */
    public String actorName() {
        return username != null ? username : sub;
    }
}
