package eu.simpl.onboarding.domain;

/** How the applicant logged in (token claim authProvider, decision E1). Absent or unknown values read as SIMPL_AUTH. */
public enum AuthProvider {
    SIMPL_AUTH,
    EIDAS,
    OID4VP;

    public static AuthProvider fromClaim(Object claim) {
        if (claim instanceof String value) {
            for (AuthProvider provider : values()) {
                if (provider.name().equalsIgnoreCase(value.trim())) {
                    return provider;
                }
            }
        }
        return SIMPL_AUTH;
    }
}
