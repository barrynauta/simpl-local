package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Persistence of webhook subscriptions. */
public interface WebhookRepository {

    /**
     * Stores a subscription unless one with the same id exists.
     *
     * @param webhook the subscription
     * @param now creation time
     * @return true when stored, false when the id already exists
     */
    boolean create(Webhook webhook, Instant now);

    /**
     * Lists all subscriptions, oldest first.
     *
     * @return the subscriptions
     */
    List<Webhook> findAll();

    /**
     * Finds a subscription.
     *
     * @param webhookId the id
     * @return the subscription or empty
     */
    Optional<Webhook> find(String webhookId);

    /**
     * Deletes a subscription.
     *
     * @param webhookId the id
     * @return true when it existed
     */
    boolean delete(String webhookId);

    /**
     * Records a failed delivery.
     *
     * @param webhookId the id
     * @return the number of consecutive failures after this one
     */
    int recordFailure(String webhookId);

    /**
     * Records a successful delivery, which resets the failure count.
     *
     * @param webhookId the id
     */
    void recordSuccess(String webhookId);
}
