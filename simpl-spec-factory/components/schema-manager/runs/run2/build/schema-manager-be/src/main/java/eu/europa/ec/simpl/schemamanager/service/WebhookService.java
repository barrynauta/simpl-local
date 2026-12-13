package eu.europa.ec.simpl.schemamanager.service;

import eu.europa.ec.simpl.schemamanager.domain.ConflictException;
import eu.europa.ec.simpl.schemamanager.domain.NotFoundException;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.domain.WebhookRules;
import eu.europa.ec.simpl.schemamanager.store.WebhookRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Use cases of the webhook operations (D29). */
public class WebhookService {

    /** Detail of a duplicate subscription (OpenAPI example). */
    public static final String DUPLICATE = "Webhook with the same targetUrl and events already exists.";

    private static final Logger LOG = LoggerFactory.getLogger(WebhookService.class);

    private final WebhookRepository repository;
    private final WriteLock writeLock;

    /**
     * @param repository the store
     * @param writeLock the write lock
     */
    public WebhookService(WebhookRepository repository, WriteLock writeLock) {
        this.repository = repository;
        this.writeLock = writeLock;
    }

    /**
     * @param targetUrl target URL as sent
     * @param events events as sent
     * @return the new subscription
     */
    public Webhook subscribe(String targetUrl, List<String> events) {
        String normalised = WebhookRules.normaliseTargetUrl(targetUrl);
        List<SchemaEventType> eventTypes = WebhookRules.parseEvents(events);
        Webhook webhook = new Webhook(WebhookRules.webhookId(normalised, eventTypes), normalised, eventTypes, 0);
        try (WriteLock.Held held = writeLock.acquire()) {
            if (repository.find(webhook.webhookId()).isPresent()) {
                throw new ConflictException(DUPLICATE);
            }
            repository.insert(webhook);
        }
        LOG.atInfo()
                .addKeyValue("webhookId", webhook.webhookId().toString())
                .addKeyValue("events", events)
                .log("Webhook subscription created");
        return webhook;
    }

    /** @return all subscriptions */
    public List<Webhook> list() {
        return repository.findAll();
    }

    /**
     * @param webhookId the id as given in the path
     */
    public void delete(String webhookId) {
        Optional<UUID> id = parse(webhookId);
        boolean deleted;
        try (WriteLock.Held held = writeLock.acquire()) {
            deleted = id.isPresent() && repository.delete(id.get());
        }
        if (!deleted) {
            throw NotFoundException.simpl("Webhook with id '" + webhookId + "' was not found");
        }
        LOG.atInfo().addKeyValue("webhookId", webhookId).log("Webhook subscription deleted");
    }

    private static Optional<UUID> parse(String value) {
        try {
            UUID id = UUID.fromString(value);
            return id.toString().equalsIgnoreCase(value) ? Optional.of(id) : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
