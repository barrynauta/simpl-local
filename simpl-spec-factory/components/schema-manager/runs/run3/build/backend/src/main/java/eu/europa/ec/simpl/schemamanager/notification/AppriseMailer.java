package eu.europa.ec.simpl.schemamanager.notification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.config.CorrelationId;
import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Sends one e-mail through the Apprise API (D25, D41): POST {APPRISE_BASE_URL}/notify/ with the
 * e-mail service URL of the recipient, the title and the plain-text body.
 */
@Component
public class AppriseMailer {

    private final RestClient apprise;
    private final String mailUrlTemplate;
    private final ObjectMapper json;

    public AppriseMailer(SchemaManagerProperties properties, RestClient.Builder builder, ObjectMapper json) {
        this.json = json;
        SchemaManagerProperties.Notification notification = properties.notification();
        this.apprise = builder.clone().baseUrl(notification.appriseBaseUrl()).build();
        this.mailUrlTemplate = notification.appriseMailUrl();
    }

    /**
     * Sends an e-mail.
     *
     * @param recipient e-mail address
     * @param email subject and body
     * @throws org.springframework.web.client.RestClientException when Apprise does not accept it
     */
    public void send(String recipient, ProviderEmail email) {
        String url = mailUrlTemplate.replace("{recipient}", URLEncoder.encode(recipient, StandardCharsets.UTF_8));
        byte[] payload;
        try {
            payload = json.writeValueAsBytes(
                    Map.of("urls", url, "title", email.subject(), "body", email.body(), "format", "text"));
        } catch (JsonProcessingException e) {
            throw new java.io.UncheckedIOException("Could not write the Apprise request", e);
        }
        // A fixed Content-Length: the Apprise API does not accept a chunked request body.
        apprise.post()
                .uri("/notify/")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .contentLength(payload.length)
                .header(CorrelationId.HEADER, CorrelationId.current())
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }
}
