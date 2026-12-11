package eu.europa.ec.simpl.onboarding.support;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import java.util.List;
import java.util.UUID;

/** Unsigned test tokens: the backend only decodes claims (E2). */
public final class Tokens {

    private Tokens() {}

    public static String token(String sub, String username, String realm, String idp, String... roles) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(sub)
                .issuer("http://localhost:8396/auth/realms/" + realm)
                .claim("preferred_username", username)
                .claim("given_name", "Given " + username)
                .claim("family_name", "Family " + username)
                .claim("email", username + "@example.org")
                .claim("client-roles", List.of(roles))
                .claim("idp", idp)
                .build();
        return new PlainJWT(claims).serialize();
    }

    public static String applicant(String username) {
        return token(
                UUID.nameUUIDFromBytes(username.getBytes()).toString(),
                username,
                "onboarding",
                "keycloak",
                "APPLICANT");
    }

    public static String eidasApplicant(String username) {
        return token(
                UUID.nameUUIDFromBytes(username.getBytes()).toString(), username, "onboarding", "eidas", "APPLICANT");
    }

    public static String notary() {
        return token("notary-sub", "notary1", "authority", "keycloak", "NOTARY");
    }

    public static String manager() {
        return token("manager-sub", "manager1", "authority", "keycloak", "T2IAA_M");
    }

    public static String other() {
        return token("other-sub", "other1", "authority", "keycloak", "SD_PUBLISHER");
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }
}
