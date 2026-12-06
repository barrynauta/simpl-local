package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.store.Json;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Tokens of the Offboarding service (ARCHITECTURE.md section 6, E101): a service token per scope (client
 * credentials) and the operator token exchanged for one with the Identity Provider's audience (RFC 8693, O6).
 */
@Component
public class TokenService {

    /** No token could be obtained. */
    public static class TokenUnavailableException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public TokenUnavailableException(String message) {
            super(message);
        }
    }

    private record Cached(String token, Instant expiresAt) {
    }

    private final HttpJson http;
    private final OffboardingProperties props;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public TokenService(HttpJson http, OffboardingProperties props) {
        this.http = http;
        this.props = props;
    }

    /** A service token carrying the given scope. */
    public String serviceToken(String scope) {
        Cached c = cache.get(scope);
        if (c != null && Instant.now().isBefore(c.expiresAt())) {
            return c.token();
        }
        String form = "grant_type=client_credentials&client_id=" + enc(props.clientId()) + "&client_secret="
                + enc(props.clientSecret()) + "&scope=" + enc(scope);
        Cached fresh = request(form);
        cache.put(scope, fresh);
        return fresh.token();
    }

    /** The operator's token exchanged for one with the Identity Provider as audience and the operator as subject. */
    public String exchange(String operatorToken) {
        String form = "grant_type=" + enc("urn:ietf:params:oauth:grant-type:token-exchange")
                + "&client_id=" + enc(props.clientId()) + "&client_secret=" + enc(props.clientSecret())
                + "&subject_token=" + enc(operatorToken)
                + "&subject_token_type=" + enc("urn:ietf:params:oauth:token-type:access_token")
                + "&requested_token_type=" + enc("urn:ietf:params:oauth:token-type:access_token")
                + "&audience=" + enc(props.exchangeAudience());
        return request(form).token();
    }

    private Cached request(String form) {
        HttpJson.Answer a = http.postForm(props.tokenUrl(), form);
        if (!a.ok()) {
            throw new TokenUnavailableException("token endpoint answered " + a.status());
        }
        try {
            JsonNode n = Json.read(a.body());
            String token = n.path("access_token").asString(null);
            if (token == null || token.isBlank()) {
                throw new TokenUnavailableException("no access token");
            }
            long expiresIn = n.path("expires_in").asLong(60);
            return new Cached(token, Instant.now().plusSeconds(Math.max(1, expiresIn - 15)));
        } catch (RuntimeException e) {
            if (e instanceof TokenUnavailableException t) {
                throw t;
            }
            throw new TokenUnavailableException("token answer not readable");
        }
    }

    private static String enc(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
    }
}
