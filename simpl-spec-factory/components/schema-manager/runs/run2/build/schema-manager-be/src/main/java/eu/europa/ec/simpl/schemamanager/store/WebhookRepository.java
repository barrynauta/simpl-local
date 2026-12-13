package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Store access for webhook subscriptions. Every method may throw {@link StoreException}. */
public interface WebhookRepository {

    /** Most subscriptions the list returns (NFR-05). */
    int MAX_SUBSCRIPTIONS = 10_000;

    /** @return all subscriptions, at most {@link #MAX_SUBSCRIPTIONS} */
    List<Webhook> findAll();

    /**
     * @param webhookId webhook id
     * @return the subscription, or empty
     */
    Optional<Webhook> find(UUID webhookId);

    /** @param webhook a new subscription */
    void insert(Webhook webhook);

    /**
     * @param webhookId webhook id
     * @return whether a subscription was deleted
     */
    boolean delete(UUID webhookId);

    /**
     * @param webhookId webhook id
     * @param failureCount the new failure count
     */
    void updateFailureCount(UUID webhookId, int failureCount);
}
