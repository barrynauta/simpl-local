package eu.simpl.onboarding.client;

import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.ClientCredentialsOAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestClient;

/**
 * RestClients of the outgoing calls. They come from the framework builder, so Micrometer Tracing adds the W3C
 * traceparent header to every call (D30).
 */
@Configuration
public class Clients {

    /** Dependencies of D23: connect 2 s, read 5 s. */
    @Bean
    RestClient dependencyRestClient(RestClient.Builder builder) {
        return builder.clone().requestFactory(Dependencies.requestFactory(Duration.ofSeconds(5))).build();
    }

    /** External validation service of D22: connect 2 s, read 10 s, no redirects. */
    @Bean
    RestClient validationRestClient(RestClient.Builder builder) {
        return builder.clone().requestFactory(Dependencies.requestFactory(Duration.ofSeconds(10))).build();
    }

    /** Client-credentials token of the onboarding-be service account for the Keycloak admin API (E1, D72). */
    @Bean
    org.springframework.security.oauth2.client.OAuth2AuthorizedClientService keycloakAdminTokenStore(
            ClientRegistrationRepository registrations) {
        return new InMemoryOAuth2AuthorizedClientService(registrations);
    }

    @Bean
    OAuth2AuthorizedClientManager keycloakAdminTokens(ClientRegistrationRepository registrations,
                                                      RestClient.Builder builder,
                                                      org.springframework.security.oauth2.client
                                                              .OAuth2AuthorizedClientService service) {
        var tokenClient = new RestClientClientCredentialsTokenResponseClient();
        tokenClient.setRestClient(builder.clone()
                .requestFactory(Dependencies.requestFactory(Duration.ofSeconds(5)))
                .messageConverters(c -> {
                    c.clear();
                    c.add(new org.springframework.http.converter.FormHttpMessageConverter());
                    c.add(new org.springframework.security.oauth2.core.http.converter
                            .OAuth2AccessTokenResponseHttpMessageConverter());
                })
                .defaultStatusHandler(new org.springframework.security.oauth2.client.http
                        .OAuth2ErrorResponseErrorHandler())
                .build());
        var provider = new ClientCredentialsOAuth2AuthorizedClientProvider();
        provider.setAccessTokenResponseClient(tokenClient);
        provider.setClockSkew(Duration.ofSeconds(30));
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, service);
        manager.setAuthorizedClientProvider(provider);
        return manager;
    }
}
