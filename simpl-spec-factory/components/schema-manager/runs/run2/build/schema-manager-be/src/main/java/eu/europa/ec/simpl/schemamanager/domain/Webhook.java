package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;
import java.util.UUID;

/**
 * A webhook subscription (CDM Webhook). It has no states (D29).
 *
 * @param webhookId UUID derived from the normalised target URL and the set of events
 * @param targetUrl normalised target URL
 * @param events subscribed event types, in the order sent
 * @param failureCount consecutive failed deliveries (D24)
 */
public record Webhook(UUID webhookId, String targetUrl, List<SchemaEventType> events, int failureCount) {

    /**
     * @param eventType an event type
     * @return whether this subscription receives the event type
     */
    public boolean subscribesTo(SchemaEventType eventType) {
        return events.contains(eventType);
    }

    /**
     * @param count new failure count
     * @return a copy with the failure count
     */
    public Webhook withFailureCount(int count) {
        return new Webhook(webhookId, targetUrl, events, count);
    }
}
