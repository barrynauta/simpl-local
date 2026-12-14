package eu.europa.ec.simpl.onboarding.web;

import java.util.Map;
import java.util.Set;

/**
 * The caller as decoded from the bearer token the Tier 1 gateway passed on (E2: the gateway checks signature and
 * roles; the backend only reads the claims, as upstream). Roles come from claim 'client-roles', the eIDAS login from
 * claim 'idp' equal to 'eidas'.
 */
public record Caller(
        String subject,
        String username,
        String firstName,
        String lastName,
        String email,
        Set<String> roles,
        boolean eidas,
        String bearerToken,
        Map<String, Object> claims) {

    public static final String APPLICANT = "APPLICANT";
    public static final String NOTARY = "NOTARY";
    public static final String T2IAA_M = "T2IAA_M";

    public boolean isNotary() {
        return roles.contains(NOTARY);
    }

    public boolean isApplicant() {
        return roles.contains(APPLICANT);
    }

    /** The applicant view applies when the caller is an applicant and not a NOTARY (D6). */
    public boolean actsAsApplicant() {
        return !isNotary();
    }

    public String authProvider() {
        return eidas ? "EIDAS" : "SIMPL_AUTH";
    }
}
