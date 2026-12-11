package eu.europa.ec.simpl.schemamanager.events;

/** Sends one schema event to one target URL, once. */
public interface WebhookSender {

    /**
     * @param targetUrl the target URL
     * @param event the event
     * @throws RuntimeException when the target cannot be reached or does not answer 2xx
     */
    void send(String targetUrl, SchemaEvent event);
}
