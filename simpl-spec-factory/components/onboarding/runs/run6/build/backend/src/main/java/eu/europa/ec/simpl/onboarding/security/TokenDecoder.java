package eu.europa.ec.simpl.onboarding.security;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.JWTParser;
import java.text.ParseException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Reads the claims of a bearer token. No signature check here: the Tier 1 gateway does that (E2). */
public final class TokenDecoder {

    private TokenDecoder() {}

    /**
     * Decodes a token into a caller.
     *
     * @param token the compact JWT
     * @return the caller
     * @throws IllegalArgumentException when the token is not a JWT or has no subject
     */
    public static Caller decode(String token) {
        JWTClaimsSet claims;
        try {
            claims = JWTParser.parse(token).getJWTClaimsSet();
        } catch (ParseException | RuntimeException e) {
            throw new IllegalArgumentException("Not a JWT", e);
        }
        String sub = string(claims, "sub");
        if (sub == null || sub.isBlank()) {
            throw new IllegalArgumentException("Token has no subject");
        }
        return new Caller(
                sub,
                string(claims, "preferred_username"),
                string(claims, "given_name"),
                string(claims, "family_name"),
                string(claims, "email"),
                roles(claims),
                string(claims, "idp"),
                realm(string(claims, "iss")),
                token);
    }

    static Set<String> roles(JWTClaimsSet claims) {
        Set<String> roles = new LinkedHashSet<>();
        Object clientRoles = claims.getClaim("client-roles");
        addAll(roles, clientRoles);
        if (roles.isEmpty()) {
            Object realmAccess = claims.getClaim("realm_access");
            if (realmAccess instanceof Map<?, ?> m) {
                addAll(roles, m.get("roles"));
            }
        }
        return Set.copyOf(roles);
    }

    private static void addAll(Set<String> target, Object value) {
        if (value instanceof Collection<?> c) {
            c.forEach(v -> {
                if (v != null) {
                    target.add(v.toString());
                }
            });
        } else if (value instanceof String s && !s.isBlank()) {
            for (String part : s.split("[,\\s]+")) {
                if (!part.isBlank()) {
                    target.add(part);
                }
            }
        }
    }

    private static String string(JWTClaimsSet claims, String name) {
        Object v = claims.getClaim(name);
        if (v == null) {
            return null;
        }
        if (v instanceof Collection<?> c) {
            return c.isEmpty() ? null : String.valueOf(c.iterator().next());
        }
        return v.toString();
    }

    static String realm(String issuer) {
        if (issuer == null) {
            return null;
        }
        int i = issuer.lastIndexOf("/realms/");
        if (i < 0) {
            return null;
        }
        String rest = issuer.substring(i + "/realms/".length());
        int slash = rest.indexOf('/');
        return slash < 0 ? rest : rest.substring(0, slash);
    }
}
