package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.observability.Json;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Tokens for outgoing calls (section 6 of the architecture): service tokens of client offboarding-be per scope
 * (client credentials, cached until shortly before expiry), and the operator's token exchanged for one with the
 * Identity Provider as audience and the operator as subject (RFC 8693, O6, m4). The operator's own token is
 * never forwarded.
 */
@Component
public class TokenService {

    private static final Duration EARLY = Duration.ofSeconds(20);

    private final NeighbourHttp http;
    private final OffboardingProperties props;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public TokenService(NeighbourHttp http, OffboardingProperties props) {
        this.http = http;
        this.props = props;
    }

    private record Cached(String token, Instant refreshAt) {
    }

    /** A service token with the given scope, or empty when Keycloak gives none. */
    public Optional<String> serviceToken(String scope, Deadline deadline) {
        Cached cached = cache.get(scope);
        if (cached != null && Instant.now().isBefore(cached.refreshAt())) {
            return Optional.of(cached.token());
        }
        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "client_credentials");
        form.put("client_id", props.clientId());
        form.put("client_secret", props.clientSecret());
        form.put("scope", scope);
        Optional<JsonNode> answer = post(form, deadline);
        answer.ifPresent(node -> cache.put(scope, new Cached(node.path("access_token").asString(),
                Instant.now().plusSeconds(Math.max(1, node.path("expires_in").asLong(60))).minus(EARLY))));
        return answer.map(node -> node.path("access_token").asString());
    }

    /** The operator's token exchanged for the Identity Provider audience, or empty when refused. */
    public Optional<String> exchange(String operatorToken, Deadline deadline) {
        if (operatorToken == null) {
            return Optional.empty();
        }
        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "urn:ietf:params:oauth:grant-type:token-exchange");
        form.put("client_id", props.clientId());
        form.put("client_secret", props.clientSecret());
        form.put("subject_token", operatorToken);
        form.put("subject_token_type", "urn:ietf:params:oauth:token-type:access_token");
        form.put("requested_token_type", "urn:ietf:params:oauth:token-type:access_token");
        form.put("audience", props.idpAudience());
        return post(form, deadline).map(node -> node.path("access_token").asString());
    }

    private Optional<JsonNode> post(Map<String, String> form, Deadline deadline) {
        StringBuilder body = new StringBuilder();
        form.forEach((k, v) -> {
            if (!body.isEmpty()) {
                body.append('&');
            }
            body.append(URLEncoder.encode(k, StandardCharsets.UTF_8)).append('=')
                    .append(URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8));
        });
        NeighbourHttp.Call call = new NeighbourHttp.Call("POST", URI.create(props.tokenUrl()), null, null, Map.of(), body.toString());
        NeighbourHttp.Reply reply = http.send(call, deadline, NeighbourHttp.WRITE_RETRY);
        if (reply.status() != 200) {
            return Optional.empty();
        }
        JsonNode node = Json.parse(reply.body());
        if (node == null || !node.path("access_token").isString() || node.path("access_token").asString().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(node);
    }
}
