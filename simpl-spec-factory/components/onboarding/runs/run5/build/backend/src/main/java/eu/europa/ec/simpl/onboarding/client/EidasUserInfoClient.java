package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Fetches the eIDAS document of the logged-in user from the Tier 1 authentication provider (D18: server-to-server,
 * with the user's own token). The URL is configuration (EIDAS_USER_INFO_URL); the input does not fix the path.
 */
@Component
public class EidasUserInfoClient {

    static final String NAME = "eIDAS authentication provider";

    private final RestClient restClient;
    private final String url;

    public EidasUserInfoClient(RestClient dependencyRestClient, OnboardingProperties properties) {
        this.restClient = dependencyRestClient;
        this.url = properties.dependencies().eidasUserInfoUrl();
    }

    public byte[] fetch(String callerToken) {
        return DependencyCalls.call(
                NAME,
                () -> restClient
                        .get()
                        .uri(url)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + callerToken)
                        .accept(MediaType.APPLICATION_JSON)
                        .retrieve()
                        .body(byte[].class));
    }
}
