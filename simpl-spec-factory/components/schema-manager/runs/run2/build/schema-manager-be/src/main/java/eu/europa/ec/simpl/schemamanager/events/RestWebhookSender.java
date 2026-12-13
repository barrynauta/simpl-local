package eu.europa.ec.simpl.schemamanager.events;

import eu.europa.ec.simpl.schemamanager.config.CorrelationId;
import java.net.URI;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Sends a schema event with Spring's RestClient: Content-Type application/json, the correlation id,
 * connect timeout 2 s and read timeout 30 s (set on the client), no redirects.
 */
public class RestWebhookSender implements WebhookSender {

    private final RestClient restClient;

    /** @param restClient the client for webhook calls */
    public RestWebhookSender(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public void send(String targetUrl, SchemaEvent event) {
        String correlationId = MDC.get(CorrelationId.MDC_KEY);
        restClient
                .post()
                .uri(URI.create(targetUrl))
                .contentType(MediaType.APPLICATION_JSON)
                .headers(headers -> {
                    if (correlationId != null) {
                        headers.set(CorrelationId.HEADER, correlationId);
                    }
                })
                .body(event)
                .retrieve()
                .toBodilessEntity();
    }
}
