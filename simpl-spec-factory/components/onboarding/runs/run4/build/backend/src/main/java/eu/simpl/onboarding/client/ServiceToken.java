package eu.simpl.onboarding.client;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.JsonNode;

/**
 * Client-credentials tokens of the component's own service accounts (D22 owner answer O49), cached until
 * shortly before they expire. Realm 'onboarding' client onboarding-sa; realm 'authority' for the NOTARY lookup.
 */
@Component
public class ServiceToken {

    private record Cached(String token, Instant expires) {
    }

    private final OnboardingProperties props;
    private final Http http;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public ServiceToken(OnboardingProperties props, Http http) {
        this.props = props;
        this.http = http;
    }

    /** Token of onboarding-sa in the applicant realm. */
    public String onboarding() {
        OnboardingProperties.Clients c = props.clients();
        return token(c.keycloakRealm(), c.serviceClientId(), c.serviceClientSecret());
    }

    /** Token of the authority realm client used to list NOTARY users; null when none is configured. */
    public String authority() {
        OnboardingProperties.Clients c = props.clients();
        if (c.notaryClientId() == null || c.notaryClientId().isBlank()) {
            return null;
        }
        return token(c.notaryRealm(), c.notaryClientId(), c.notaryClientSecret());
    }

    public void invalidate() {
        cache.clear();
    }

    private String token(String realm, String clientId, String secret) {
        String key = realm + "/" + clientId;
        Cached c = cache.get(key);
        if (c != null && Instant.now().isBefore(c.expires())) {
            return c.token();
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", secret);
        JsonNode body = http.client(props.clients().keycloakUrl())
                .post().uri("/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);
        if (body == null || body.get("access_token") == null) {
            throw new IllegalStateException("No access token from Keycloak");
        }
        String token = body.get("access_token").asString();
        long ttl = body.has("expires_in") ? body.get("expires_in").asLong() : 60;
        cache.put(key, new Cached(token, Instant.now().plusSeconds(Math.max(5, ttl - 30))));
        return token;
    }
}
