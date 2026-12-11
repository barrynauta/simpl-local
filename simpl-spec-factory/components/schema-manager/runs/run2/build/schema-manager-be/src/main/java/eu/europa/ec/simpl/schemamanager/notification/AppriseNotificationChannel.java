package eu.europa.ec.simpl.schemamanager.notification;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Sends an e-mail through the Apprise API (stateless notify, D25). The Apprise target is built from
 * a template with the placeholder {email}, for example
 * mailto://mailpit:1025?from=schema-manager@simpl.local&amp;to={email}.
 */
public class AppriseNotificationChannel implements NotificationChannel {

    private final RestClient apprise;
    private final String targetTemplate;

    /**
     * @param apprise client with the Apprise base URL
     * @param targetTemplate Apprise URL template with {email}
     */
    public AppriseNotificationChannel(RestClient apprise, String targetTemplate) {
        this.apprise = apprise;
        this.targetTemplate = targetTemplate;
    }

    @Override
    public void send(String recipient, ProviderMessages.Message message) {
        String target = targetTemplate.replace("{email}", URLEncoder.encode(recipient, StandardCharsets.UTF_8));
        apprise.post()
                .uri("/notify/")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "urls",
                        target,
                        "title",
                        message.subject(),
                        "body",
                        message.body(),
                        "type",
                        "info",
                        "format",
                        "text"))
                .retrieve()
                .toBodilessEntity();
    }
}
