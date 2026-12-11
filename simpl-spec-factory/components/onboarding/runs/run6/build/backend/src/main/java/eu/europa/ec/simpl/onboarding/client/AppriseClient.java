package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Sends one plain-text e-mail through the Apprise API (D20 as amended: notification service through Apprise). */
@Component
public class AppriseClient {

    private final RestClient client;
    private final OnboardingProperties.Notification cfg;

    public AppriseClient(RestClient.Builder builder, OnboardingProperties props) {
        this.cfg = props.notification();
        var d = props.dependencies();
        this.client = Http.client(builder, null, d.connectTimeout(), d.readTimeout());
    }

    public void send(String to, String subject, String body) {
        String target = cfg.targetTemplate().replace("{to}", URLEncoder.encode(to, StandardCharsets.UTF_8));
        Map<String, String> payload = Map.of("urls", target, "title", subject, "body", body, "format", "text");
        Http.run(
                "Notification service",
                () -> client.post()
                        .uri(cfg.appriseUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity());
    }
}
