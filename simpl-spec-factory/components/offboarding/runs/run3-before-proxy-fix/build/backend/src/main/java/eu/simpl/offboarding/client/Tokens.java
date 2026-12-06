package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.OffboardingProperties;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Service tokens per scope (client credentials) and the exchanged operator token (RFC 8693, O6, m4). */
@Component
public class Tokens {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Duration CACHE = Duration.ofSeconds(30);
    private final Http http;
    private final OffboardingProperties props;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    private record Cached(String token, Instant until) {
    }

    public Tokens(Http http, OffboardingProperties props) {
        this.http = http;
        this.props = props;
    }

    public String service(String scope) {
        Cached c = cache.get(scope);
        if (c != null && c.until().isAfter(Instant.now())) {
            return c.token();
        }
        String token = http.form(props.tokenUri(), "grant_type=client_credentials" + client()
                + "&scope=" + enc(scope), TIMEOUT);
        cache.put(scope, new Cached(token, Instant.now().plus(CACHE)));
        return token;
    }

    public String exchange(String operatorToken) {
        return http.form(props.tokenUri(), "grant_type=" + enc("urn:ietf:params:oauth:grant-type:token-exchange")
                + client() + "&subject_token=" + enc(operatorToken)
                + "&subject_token_type=" + enc("urn:ietf:params:oauth:token-type:access_token")
                + "&requested_token_type=" + enc("urn:ietf:params:oauth:token-type:access_token")
                + "&audience=" + enc(props.exchangeAudience()), TIMEOUT);
    }

    private String client() {
        return "&client_id=" + enc(props.clientId()) + "&client_secret=" + enc(props.clientSecret());
    }

    private static String enc(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
    }
}
