package eu.europa.ec.simpl.offboarding.client;

import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Tokens for outbound calls through Spring Security's OAuth2 client: the service token (client credentials, scopes of
 * E101) and the operator token exchanged for audience identity-provider with the operator as subject (O6, m4).
 */
public class TokenProvider {
    public static final String SERVICE = "service";
    public static final String EXCHANGE = "exchange";
    private final OAuth2AuthorizedClientManager manager;

    public TokenProvider(OAuth2AuthorizedClientManager manager) {
        this.manager = manager;
    }

    public String service() throws CallFailure {
        return authorize(OAuth2AuthorizeRequest.withClientRegistrationId(SERVICE)
                .principal("offboarding-be")
                .build());
    }

    public String exchanged(Jwt operator) throws CallFailure {
        if (operator == null) {
            throw new CallFailure(CallFailure.Kind.TOKEN, "no operator token", null);
        }
        return authorize(OAuth2AuthorizeRequest.withClientRegistrationId(EXCHANGE)
                .principal(new JwtAuthenticationToken(operator))
                .build());
    }

    private String authorize(OAuth2AuthorizeRequest request) throws CallFailure {
        try {
            OAuth2AuthorizedClient c = manager.authorize(request);
            if (c == null) {
                throw new CallFailure(CallFailure.Kind.TOKEN, "no token", null);
            }
            return c.getAccessToken().getTokenValue();
        } catch (RuntimeException e) {
            throw new CallFailure(CallFailure.Kind.TOKEN, "token request failed", e);
        }
    }
}
