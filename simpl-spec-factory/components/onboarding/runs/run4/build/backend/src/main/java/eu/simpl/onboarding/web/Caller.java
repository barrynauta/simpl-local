package eu.simpl.onboarding.web;

import com.nimbusds.jwt.JWTParser;
import eu.simpl.onboarding.error.ApiException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The caller as the Tier 1 gateway passes it (E2 as changed by O45): the backend decodes the bearer token's
 * claims and checks no signature; roles come from 'client-roles', an eIDAS login from 'idp' equal to 'eidas'.
 */
public record Caller(String token, String subject, String username, String firstName, String lastName,
                     String email, Set<String> roles, String idp, String issuer) {

    public static final String APPLICANT = "APPLICANT";
    public static final String NOTARY = "NOTARY";
    public static final String MANAGER = "T2IAA_M";

    public boolean isNotary() {
        return roles.contains(NOTARY);
    }

    public boolean isApplicant() {
        return roles.contains(APPLICANT);
    }

    public boolean isEidasLogin() {
        return "eidas".equalsIgnoreCase(idp);
    }

    public String authProvider() {
        return isEidasLogin() ? "EIDAS" : "SIMPL_AUTH";
    }

    /** Decodes the bearer token of an Authorization header; 401 when there is none or it cannot be read. */
    public static Caller fromAuthorization(String header, JsonMapper mapper) {
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw ApiException.unauthorized("The user is not authenticated");
        }
        String token = header.substring(7).trim();
        JsonNode claims;
        try {
            // Nimbus JOSE+JWT parses the token (REUSE-01). The signature is not checked here: the Tier 1
            // gateway checks it and the backend trusts the gateway, as upstream (build profile E2).
            claims = mapper.valueToTree(JWTParser.parse(token).getJWTClaimsSet().toJSONObject());
        } catch (java.text.ParseException | RuntimeException e) {
            throw ApiException.unauthorized("The user is not authenticated");
        }
        if (claims == null || !claims.isObject() || text(claims, "sub") == null) {
            throw ApiException.unauthorized("The user is not authenticated");
        }
        Set<String> roles = new LinkedHashSet<>();
        addAll(roles, claims.get("client-roles"));
        JsonNode realmAccess = claims.get("realm_access");
        if (realmAccess != null && realmAccess.isObject()) {
            addAll(roles, realmAccess.get("roles"));
        }
        return new Caller(token, text(claims, "sub"), text(claims, "preferred_username"),
                text(claims, "given_name"), text(claims, "family_name"), text(claims, "email"),
                Set.copyOf(roles), text(claims, "idp"), text(claims, "iss"));
    }

    private static void addAll(Collection<String> target, JsonNode node) {
        if (node == null) {
            return;
        }
        if (node.isArray()) {
            for (JsonNode n : node) {
                if (n.isString()) {
                    target.add(n.asString());
                }
            }
        } else if (node.isString()) {
            target.addAll(List.of(node.asString().split("[,\\s]+")));
        }
    }

    private static String text(JsonNode claims, String name) {
        JsonNode n = claims.get(name);
        return n != null && n.isString() && !n.asString().isBlank() ? n.asString() : null;
    }


    public Map<String, Object> summary() {
        return Map.of("username", username == null ? "" : username, "roles", roles);
    }
}
