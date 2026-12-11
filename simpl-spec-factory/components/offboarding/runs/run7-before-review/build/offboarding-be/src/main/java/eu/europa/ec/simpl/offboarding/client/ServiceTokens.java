package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.service.NeighbourException;
import eu.europa.ec.simpl.offboarding.service.NeighbourException.Kind;
import eu.europa.ec.simpl.offboarding.service.Ports;
import java.util.HashMap;
import java.util.List;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.TokenExchangeOAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.endpoint.RestClientTokenExchangeTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * The Offboarding service's tokens through Spring Security's OAuth 2.0 client: one client-credentials registration
 * per scope (E101) and the standard token exchange of the operator token for the Identity Provider's audience (O6).
 */
public class ServiceTokens implements Ports.Tokens {
    public static final String PARTICIPANT_READ = "participant:read";
    public static final String PARTICIPANT_OFFBOARD = "participant:offboard";
    public static final String RESOURCE_DESCRIPTION_READ = "resourceDescription:read";
    public static final String USER_DISABLE = "user:disable";
    public static final String TIER1_USERS_READ = "tier1Users:read";
    static final List<String> SCOPES =
            List.of(PARTICIPANT_READ, PARTICIPANT_OFFBOARD, RESOURCE_DESCRIPTION_READ, USER_DISABLE, TIER1_USERS_READ);
    private static final String EXCHANGE = "exchange";
    private static final String SUBJECT = "subject_token";

    private final AuthorizedClientServiceOAuth2AuthorizedClientManager manager;

    public ServiceTokens(String tokenUri, String clientId, String clientSecret, String audience) {
        List<ClientRegistration> registrations = new java.util.ArrayList<>();
        for (String scope : SCOPES) {
            registrations.add(base(scope, tokenUri, clientId, clientSecret)
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .scope(scope)
                    .build());
        }
        registrations.add(base(EXCHANGE, tokenUri, clientId, clientSecret)
                .authorizationGrantType(AuthorizationGrantType.TOKEN_EXCHANGE)
                .build());
        InMemoryClientRegistrationRepository repository = new InMemoryClientRegistrationRepository(registrations);
        manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                repository, new InMemoryOAuth2AuthorizedClientService(repository));
        RestClientTokenExchangeTokenResponseClient exchangeClient = new RestClientTokenExchangeTokenResponseClient();
        exchangeClient.addParametersConverter(grant -> {
            MultiValueMap<String, String> parameters = new LinkedMultiValueMap<>();
            parameters.add("audience", audience);
            return parameters;
        });
        TokenExchangeOAuth2AuthorizedClientProvider exchange = new TokenExchangeOAuth2AuthorizedClientProvider();
        exchange.setAccessTokenResponseClient(exchangeClient);
        exchange.setSubjectTokenResolver(context -> context.getAttribute(SUBJECT));
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .provider(exchange)
                .build());
        manager.setContextAttributesMapper(request -> new HashMap<>(request.getAttributes()));
    }

    private static ClientRegistration.Builder base(String id, String tokenUri, String clientId, String secret) {
        return ClientRegistration.withRegistrationId(id)
                .clientId(clientId)
                .clientSecret(secret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .tokenUri(tokenUri);
    }

    /** A service token with one scope. */
    public String token(String scope) {
        return authorize(OAuth2AuthorizeRequest.withClientRegistrationId(scope)
                .principal("offboarding-be")
                .build());
    }

    @Override
    public String exchange(Object operatorToken) {
        if (!(operatorToken instanceof Jwt jwt)) {
            throw new NeighbourException(Kind.PERMANENT, 0, "no operator token to exchange");
        }
        OAuth2AccessToken subject = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, jwt.getTokenValue(), jwt.getIssuedAt(), jwt.getExpiresAt());
        return authorize(OAuth2AuthorizeRequest.withClientRegistrationId(EXCHANGE)
                .principal(jwt.getSubject() + "#" + jwt.getTokenValue().hashCode())
                .attribute(SUBJECT, subject)
                .build());
    }

    private String authorize(OAuth2AuthorizeRequest request) {
        try {
            OAuth2AuthorizedClient client = manager.authorize(request);
            if (client == null) {
                throw new NeighbourException(Kind.TRANSIENT, 0, "no token for " + request.getClientRegistrationId());
            }
            return client.getAccessToken().getTokenValue();
        } catch (NeighbourException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new NeighbourException(Kind.TRANSIENT, 0, "token request failed: " + e.getMessage(), e);
        }
    }
}
