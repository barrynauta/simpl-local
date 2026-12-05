package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.OffboardingProperties;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Tokens of the Offboarding service (section 6 'Role and tokens'): a service token per scope (client credentials)
 * and the operator's token exchanged for one with the Identity Provider's audience (RFC 8693, O6).
 */
@Component
public class TokenService {
    private record Cached(String token, Instant expires) {
    }

    private final Http http;
    private final OffboardingProperties p;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public TokenService(Http http, OffboardingProperties p) {
        this.http = http;
        this.p = p;
    }

    /** Service token with exactly the given scope; null when Keycloak cannot give one. */
    public String serviceToken(String scope) {
        Cached c = cache.get(scope);
        if (c != null && c.expires().isAfter(Instant.now().plusSeconds(10))) {
            return c.token();
        }
        Http.Resp r = http.send("POST", p.tokenUrl(), null,
                form("grant_type", "client_credentials", "client_id", p.clientId(), "client_secret", p.clientSecret(),
                        "scope", scope), Duration.ofSeconds(10), null);
        String token = token(r);
        if (token != null) {
            long ttl = r.body().path("expires_in").asLong(60);
            cache.put(scope, new Cached(token, Instant.now().plusSeconds(ttl)));
        }
        return token;
    }

    /** The operator's token exchanged for one with audience identity-provider and the operator as subject. */
    public String exchange(String operatorToken) {
        Http.Resp r = http.send("POST", p.tokenUrl(), null,
                form("grant_type", "urn:ietf:params:oauth:grant-type:token-exchange", "client_id", p.clientId(),
                        "client_secret", p.clientSecret(), "subject_token", operatorToken,
                        "subject_token_type", "urn:ietf:params:oauth:token-type:access_token",
                        "requested_token_type", "urn:ietf:params:oauth:token-type:access_token",
                        "audience", p.exchangeAudience()), Duration.ofSeconds(10), null);
        return token(r);
    }

    private static String token(Http.Resp r) {
        if (!r.ok() || r.body() == null || !r.body().path("access_token").isString()) {
            return null;
        }
        return r.body().path("access_token").asString();
    }

    private static String form(String... kv) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kv.length; i += 2) {
            if (!sb.isEmpty()) {
                sb.append('&');
            }
            sb.append(kv[i]).append('=').append(URLEncoder.encode(kv[i + 1] == null ? "" : kv[i + 1],
                    StandardCharsets.UTF_8));
        }
        return sb.toString();
    }
}
