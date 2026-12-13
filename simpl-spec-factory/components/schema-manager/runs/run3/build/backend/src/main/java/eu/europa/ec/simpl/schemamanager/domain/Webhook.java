package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;

/**
 * A webhook subscription (CDM Webhook): a target URL and the event types it receives.
 *
 * @param webhookId the webhook id, a UUID derived from the normalised URL and the events (D29)
 * @param targetUrl the target URL as sent
 * @param events the subscribed event types
 * @param failureCount consecutive failed deliveries
 */
public record Webhook(String webhookId, String targetUrl, List<SchemaEventType> events, int failureCount) {

    public Webhook {
        events = List.copyOf(events);
    }

    public boolean receives(SchemaEventType eventType) {
        return events.contains(eventType);
    }
}
