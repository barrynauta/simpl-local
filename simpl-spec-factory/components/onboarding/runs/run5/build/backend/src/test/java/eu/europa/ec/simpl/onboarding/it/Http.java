package eu.europa.ec.simpl.onboarding.it;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Minimal HTTP client for the integration tests; tokens are unsigned JWTs (the backend only decodes claims, E2). */
public final class Http {

    public static final JsonMapper JSON = JsonMapper.builder().build();
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    public record Resp(int status, HttpResponse<String> raw) {
        public JsonNode json() {
            return raw.body() == null || raw.body().isEmpty() ? JSON.nullNode() : JSON.readTree(raw.body());
        }

        public String header(String name) {
            return raw.headers().firstValue(name).orElse(null);
        }
    }

    private final String base;

    public Http(int port) {
        this.base = "http://localhost:" + port;
    }

    public static String token(String sub, String username, List<String> roles, boolean eidas) {
        JWTClaimsSet.Builder b = new JWTClaimsSet.Builder()
                .subject(sub)
                .claim("preferred_username", username)
                .claim("given_name", username.substring(0, 1).toUpperCase() + username.substring(1))
                .claim("family_name", "Test")
                .claim("email", username + "@example.org")
                .claim("client-roles", roles)
                .claim("idp", eidas ? "eidas" : "keycloak");
        return new PlainJWT(b.build()).serialize();
    }

    public static String applicant(String name) {
        return token(UUID.nameUUIDFromBytes(name.getBytes()).toString(), name, List.of("APPLICANT"), false);
    }

    public static String eidasApplicant(String name) {
        return token(UUID.nameUUIDFromBytes(name.getBytes()).toString(), name, List.of("APPLICANT"), true);
    }

    public static String notary() {
        return token("notary-sub", "notary1", List.of("NOTARY"), false);
    }

    public static String manager() {
        return token("manager-sub", "manager1", List.of("T2IAA_M"), false);
    }

    public static String other() {
        return token("other-sub", "other1", List.of("SD_PUBLISHER"), false);
    }

    public Resp call(String method, String path, String token, Object body) {
        return call(method, path, token, body, Map.of());
    }

    public Resp call(String method, String path, String token, Object body, Map<String, String> headers) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path));
            if (token != null) {
                b.header("Authorization", "Bearer " + token);
            }
            headers.forEach(b::header);
            if (body == null) {
                b.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                String text = body instanceof String s ? s : JSON.writeValueAsString(body);
                if (!headers.containsKey("Content-Type")) {
                    b.header("Content-Type", "application/json");
                }
                b.method(method, HttpRequest.BodyPublishers.ofString(text));
            }
            HttpResponse<String> r = CLIENT.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Resp(r.statusCode(), r);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
