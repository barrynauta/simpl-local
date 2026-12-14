package eu.europa.ec.simpl.onboarding.client;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/**
 * Client credentials grant against Keycloak (D22 owner answer: the onboarding-sa service account; E1). Tokens are
 * cached until shortly before they expire.
 */
public class ServiceTokenProvider {

    private record Cached(String token, Instant expiresAt) {}

    private final RestClient restClient;
    private final String keycloakUrl;
    private final Clock clock;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public ServiceTokenProvider(RestClient restClient, String keycloakUrl, Clock clock) {
        this.restClient = restClient;
        this.keycloakUrl = keycloakUrl;
        this.clock = clock;
    }

    /** Returns a bearer token for the client in the realm; throws {@link DependencyException} when Keycloak fails. */
    public String token(String realm, String clientId, String clientSecret) {
        String key = realm + "|" + clientId;
        Cached cached = cache.get(key);
        Instant now = clock.instant();
        if (cached != null && cached.expiresAt().isAfter(now)) {
            return cached.token();
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret == null ? "" : clientSecret);
        JsonNode body = DependencyCalls.call(
                "Keycloak",
                () -> restClient
                        .post()
                        .uri(keycloakUrl + "/realms/{realm}/protocol/openid-connect/token", realm)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(form)
                        .retrieve()
                        .body(JsonNode.class));
        if (body == null || !body.hasNonNull("access_token")) {
            throw new DependencyException(
                    "Keycloak", org.springframework.http.HttpStatus.BAD_GATEWAY, "Keycloak gave no token", null);
        }
        String token = body.get("access_token").asString();
        long expiresIn = body.path("expires_in").asLong(60);
        cache.put(key, new Cached(token, now.plusSeconds(Math.max(5, expiresIn - 30))));
        return token;
    }
}
