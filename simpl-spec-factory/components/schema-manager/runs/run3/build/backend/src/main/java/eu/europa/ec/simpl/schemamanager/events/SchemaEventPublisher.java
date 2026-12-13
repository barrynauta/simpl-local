package eu.europa.ec.simpl.schemamanager.events;

/** Sends schema events to the webhook subscriptions (D24). */
public interface SchemaEventPublisher {

    /**
     * Delivers an event to every subscription of its type, synchronously, after the change is stored
     * and before the API answers. Failures are logged and never change the API answer.
     *
     * @param event the event
     */
    void publish(SchemaEvent event);
}
