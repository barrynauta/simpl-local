package eu.europa.ec.simpl.schemamanager.api;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.api.ApiPayloads.WebhookPayload;
import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.domain.WebhookRules;
import eu.europa.ec.simpl.schemamanager.service.WebhookService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Webhook subscriptions (D28, D29). */
@RestController
public class WebhookController {

    private final WebhookService service;

    /**
     * @param service webhook service
     */
    public WebhookController(WebhookService service) {
        this.service = service;
    }

    /**
     * POST /webhooks.
     *
     * @param body request body
     * @return the subscription
     */
    @PostMapping(path = "/webhooks", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<WebhookPayload> subscribe(@RequestBody(required = false) JsonNode body) {
        if (body == null || !body.isObject()) {
            throw new InvalidRequestException("The request body must be a JSON object with targetUrl and events.");
        }
        JsonNode targetUrl = body.get("targetUrl");
        if (targetUrl == null || !targetUrl.isTextual()) {
            throw new InvalidRequestException(WebhookRules.INVALID_TARGET_URL);
        }
        JsonNode events = body.get("events");
        if (events == null || !events.isArray()) {
            throw new InvalidRequestException("Field 'events' is required and must be a list of event types.");
        }
        List<String> eventNames = new ArrayList<>();
        for (JsonNode event : events) {
            if (!event.isTextual()) {
                throw new InvalidRequestException("Field 'events' must contain only event type names.");
            }
            eventNames.add(event.textValue());
        }
        Webhook webhook = service.subscribe(targetUrl.textValue(), eventNames);
        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                .body(WebhookPayload.of(webhook));
    }

    /**
     * GET /webhooks.
     *
     * @return all subscriptions
     */
    @GetMapping("/webhooks")
    public ResponseEntity<List<WebhookPayload>> list() {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                .body(service.list().stream().map(WebhookPayload::of).toList());
    }

    /**
     * DELETE /webhooks/{webhookId}.
     *
     * @param webhookId id
     * @return 204
     */
    @DeleteMapping("/webhooks/{webhookId}")
    public ResponseEntity<Void> delete(@PathVariable String webhookId) {
        service.delete(webhookId);
        return ResponseEntity.noContent().build();
    }
}
