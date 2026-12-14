package eu.europa.ec.simpl.offboarding.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Obtains the tokens the service sends to its neighbours (E101, D150): the service token via the
 * client credentials grant with a narrow scope, and the exchanged operator token (audience
 * identity-provider, the operator as subject) for the Identity Provider credential calls. Each
 * token is cached until shortly before it expires.
 */
@Component
public class TokenService {

    private static final String EXCHANGE_GRANT = "urn:ietf:params:oauth:grant-type:token-exchange";
    private static final String ACCESS_TOKEN_TYPE = "urn:ietf:params:oauth:token-type:access_token";

    private final OffboardingProperties props;
    private final ObjectMapper mapper;
    private final RequestContext ctx;
    private final RestClient client;
    private final Map<String, CachedToken> cache = new ConcurrentHashMap<>();

    public TokenService(OffboardingProperties props, ObjectMapper mapper, RequestContext ctx) {
        this.props = props;
        this.mapper = mapper;
        this.ctx = ctx;
        this.client = RestClient.builder()
                .requestFactory(factory(props))
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    private static JdkClientHttpRequestFactory factory(OffboardingProperties props) {
        long millis = props.getCallTimeout().toMillis();
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(millis))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(millis));
        return factory;
    }

    /** A service token with the given scope, from the service account (E101). */
    public String serviceToken(String scope) {
        CachedToken cached = cache.get(scope);
        if (cached != null && cached.expiresAt().isAfter(Instant.now().plusSeconds(30))) {
            return cached.token();
        }
        TokenResponse response = post(Map.of(
                "grant_type",
                "client_credentials",
                "client_id",
                props.getClientId(),
                "client_secret",
                props.getClientSecret(),
                "scope",
                scope));
        cache.put(scope, new CachedToken(response.accessToken(), expiresAt(response)));
        return response.accessToken();
    }

    /** The operator's token exchanged for the Identity Provider audience, the operator as subject (D150, E101). */
    public String exchangedOperatorToken() {
        String operatorToken = ctx.operatorToken();
        if (operatorToken == null) {
            throw new IllegalStateException("No operator token to exchange");
        }
        CachedToken cached = cache.get("exchange:" + operatorToken);
        if (cached != null && cached.expiresAt().isAfter(Instant.now().plusSeconds(30))) {
            return cached.token();
        }
        TokenResponse response = post(Map.of(
                "grant_type",
                EXCHANGE_GRANT,
                "client_id",
                props.getClientId(),
                "client_secret",
                props.getClientSecret(),
                "subject_token",
                operatorToken,
                "subject_token_type",
                ACCESS_TOKEN_TYPE,
                "audience",
                props.getIdpAudience()));
        String token = response.accessToken();
        cache.put("exchange:" + operatorToken, new CachedToken(token, expiresAt(response)));
        return token;
    }

    private TokenResponse post(Map<String, String> form) {
        String body = form.entrySet().stream()
                .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
                .collect(Collectors.joining("&"));
        String response = client.post()
                .uri(props.getTokenUrl())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .body(String.class);
        try {
            return mapper.readValue(response, TokenResponse.class);
        } catch (Exception e) {
            throw new IllegalStateException("The token endpoint answered an unreadable body", e);
        }
    }

    private static Instant expiresAt(TokenResponse response) {
        long seconds = response.expiresIn() == null ? 60 : response.expiresIn();
        return Instant.now().plusSeconds(Math.max(1, seconds));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private record CachedToken(String token, Instant expiresAt) {}

    private record TokenResponse(
            @JsonProperty("access_token") String accessToken, @JsonProperty("expires_in") Long expiresIn) {}
}
