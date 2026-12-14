package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Sends one plain-text e-mail through the Apprise API (D20 as amended, E7): POST /notify/ with a mailto URL. */
@Component
public class AppriseClient {

    static final String NAME = "Apprise";

    private final RestClient restClient;
    private final OnboardingProperties.Notification config;

    public AppriseClient(RestClient dependencyRestClient, OnboardingProperties properties) {
        this.restClient = dependencyRestClient;
        this.config = properties.notification();
    }

    public void send(String to, String subject, String body) {
        String url = config.mailUrlTemplate().replace("{to}", URLEncoder.encode(to, StandardCharsets.UTF_8));
        Map<String, String> payload = Map.of("urls", url, "title", subject, "body", body, "format", "text");
        DependencyCalls.run(
                NAME,
                () -> restClient
                        .post()
                        .uri(stripSlash(config.appriseUrl()) + "/notify/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity());
    }

    private static String stripSlash(String u) {
        return u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
    }
}
