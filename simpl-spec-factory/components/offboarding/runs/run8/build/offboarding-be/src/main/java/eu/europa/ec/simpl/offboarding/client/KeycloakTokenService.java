package eu.europa.ec.simpl.offboarding.client;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.oauth2.client.endpoint.OAuth2ClientCredentialsGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.RestClientTokenExchangeTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.TokenExchangeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/** Tokens from Keycloak through the Spring Security OAuth 2.0 client (REUSE-01: no own OAuth client). */
public class KeycloakTokenService implements TokenService {

    private record Cached(String value, Instant expiresAt) {}

    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;
    private final String exchangeAudience;
    private final Clock clock;
    private final RestClientClientCredentialsTokenResponseClient credentialsClient =
            new RestClientClientCredentialsTokenResponseClient();
    private final RestClientTokenExchangeTokenResponseClient exchangeClient =
            new RestClientTokenExchangeTokenResponseClient();
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public KeycloakTokenService(
            String tokenUri, String clientId, String clientSecret, String exchangeAudience, Clock clock) {
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.exchangeAudience = exchangeAudience;
        this.clock = clock;
        exchangeClient.addParametersConverter(request -> {
            MultiValueMap<String, String> parameters = new LinkedMultiValueMap<>();
            parameters.add("audience", exchangeAudience);
            return parameters;
        });
    }

    @Override
    public String serviceToken(String scope) {
        Cached cached = cache.get(scope);
        if (cached != null && clock.instant().isBefore(cached.expiresAt())) {
            return cached.value();
        }
        try {
            OAuth2AccessTokenResponse response =
                    credentialsClient.getTokenResponse(new OAuth2ClientCredentialsGrantRequest(
                            registration(scope, AuthorizationGrantType.CLIENT_CREDENTIALS)));
            OAuth2AccessToken token = response.getAccessToken();
            Instant expires = token.getExpiresAt() == null
                    ? clock.instant().plusSeconds(30)
                    : token.getExpiresAt().minus(Duration.ofSeconds(15));
            cache.put(scope, new Cached(token.getTokenValue(), expires));
            return token.getTokenValue();
        } catch (RuntimeException e) {
            throw new NeighbourUnavailableException("No service token for scope " + scope, e);
        }
    }

    @Override
    public String exchange(String operatorToken) {
        try {
            OAuth2AccessToken subject =
                    new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, operatorToken, null, null);
            OAuth2AccessTokenResponse response = exchangeClient.getTokenResponse(new TokenExchangeGrantRequest(
                    registration(null, AuthorizationGrantType.TOKEN_EXCHANGE), subject, null));
            return response.getAccessToken().getTokenValue();
        } catch (RuntimeException e) {
            throw new NeighbourUnavailableException("The operator token could not be exchanged", e);
        }
    }

    private ClientRegistration registration(String scope, AuthorizationGrantType grant) {
        ClientRegistration.Builder builder = ClientRegistration.withRegistrationId(
                        grant.getValue() + "-" + (scope == null ? exchangeAudience : scope))
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(grant)
                .tokenUri(tokenUri);
        if (scope != null) {
            builder.scope(scope);
        }
        return builder.build();
    }
}
