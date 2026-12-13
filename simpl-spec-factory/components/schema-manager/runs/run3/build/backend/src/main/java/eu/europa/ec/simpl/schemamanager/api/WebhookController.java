package eu.europa.ec.simpl.schemamanager.api;

import com.fasterxml.jackson.databind.JsonNode;
import eu.europa.ec.simpl.schemamanager.application.WebhookService;
import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.ProblemType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The three webhook operations (D28, D29). */
@RestController
public class WebhookController {

    static final String VALID_EVENTS = "SchemaPublished, SchemaRevoked";

    private final WebhookService service;

    public WebhookController(WebhookService service) {
        this.service = service;
    }

    /**
     * GET /webhooks.
     *
     * @return all subscriptions
     */
    @GetMapping(value = "/webhooks", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ApiDtos.WebhookResponse> list() {
        return service.list().stream().map(ApiDtos.WebhookResponse::of).toList();
    }

    /**
     * POST /webhooks.
     *
     * @param body CreateWebhookRequest
     * @return 201 with the subscription
     */
    @PostMapping(
            value = "/webhooks",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiDtos.WebhookResponse> subscribe(@RequestBody(required = false) JsonNode body) {
        if (body == null || !body.isObject()) {
            throw ProblemException.badRequest("The request body must be a JSON object with targetUrl and events.");
        }
        JsonNode targetUrl = body.get("targetUrl");
        if (targetUrl == null || !targetUrl.isTextual()) {
            throw ProblemException.badRequest("The targetUrl is invalid or malformed.");
        }
        List<SchemaEventType> events = events(body.get("events"));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiDtos.WebhookResponse.of(service.subscribe(targetUrl.asText(), events)));
    }

    private static List<SchemaEventType> events(JsonNode node) {
        if (node == null || !node.isArray() || node.isEmpty()) {
            throw ProblemException.badRequest("Field 'events' is required and must hold at least one event type.");
        }
        List<SchemaEventType> events = new ArrayList<>();
        for (JsonNode element : node) {
            String value = element.isValueNode() ? element.asText() : element.toString();
            Optional<SchemaEventType> type = element.isTextual() ? SchemaEventType.parse(value) : Optional.empty();
            if (type.isEmpty()) {
                throw new ProblemException(
                        ProblemType.NOT_ACCEPTABLE,
                        "'" + value + "' is not a valid event type. Valid event types are: " + VALID_EVENTS);
            }
            if (events.contains(type.get())) {
                throw ProblemException.badRequest("Field 'events' must not contain duplicate values.");
            }
            events.add(type.get());
        }
        return events;
    }

    /**
     * DELETE /webhooks/{webhookId}.
     *
     * @param webhookId the id
     * @return 204
     */
    @DeleteMapping("/webhooks/{webhookId}")
    public ResponseEntity<Void> delete(@PathVariable String webhookId) {
        service.delete(webhookId);
        return ResponseEntity.noContent().build();
    }
}
