package eu.europa.ec.simpl.schemamanager.events;

import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.store.WebhookRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.retry.support.RetryTemplate;

/**
 * Delivers schema events to the subscriptions (D24): synchronously, after the change is stored and
 * before the API answers; up to 3 attempts with exponential backoff; a subscription is deleted
 * after 10 failed deliveries and a success resets the count. A failure is logged and never
 * changes the API response. The subscriptions are served in parallel on a bounded executor, and
 * the publisher waits for all of them, so one slow receiver does not add up with the others.
 * Pattern: Publish-Subscribe with Retry, Bulkhead.
 */
public class SchemaEventPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(SchemaEventPublisher.class);

    private final WebhookRepository webhooks;
    private final WebhookSender sender;
    private final RetryTemplate retryTemplate;
    private final int maxFailures;
    private final Executor executor;

    /**
     * @param webhooks the subscriptions
     * @param sender sends one attempt
     * @param retryTemplate the retry policy
     * @param maxFailures failed deliveries after which a subscription is deleted
     */
    public SchemaEventPublisher(
            WebhookRepository webhooks, WebhookSender sender, RetryTemplate retryTemplate, int maxFailures) {
        this(webhooks, sender, retryTemplate, maxFailures, Runnable::run);
    }

    /**
     * @param webhooks the subscriptions
     * @param sender sends one attempt
     * @param retryTemplate the retry policy
     * @param maxFailures failed deliveries after which a subscription is deleted
     * @param executor runs the deliveries of one event in parallel
     */
    public SchemaEventPublisher(
            WebhookRepository webhooks,
            WebhookSender sender,
            RetryTemplate retryTemplate,
            int maxFailures,
            Executor executor) {
        this.webhooks = webhooks;
        this.sender = sender;
        this.retryTemplate = retryTemplate;
        this.maxFailures = maxFailures;
        this.executor = executor;
    }

    /**
     * Delivers the event to every subscription of its type. Never throws.
     *
     * @param event the event
     */
    public void publish(SchemaEvent event) {
        List<Webhook> targets;
        try {
            SchemaEventType type =
                    SchemaEventType.fromWireName(event.eventType()).orElseThrow();
            targets = webhooks.findAll().stream()
                    .filter(w -> w.subscribesTo(type))
                    .toList();
        } catch (RuntimeException e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("eventId", event.eventId())
                    .log("Could not read the webhook subscriptions; the event is not delivered");
            return;
        }
        Map<String, String> context = MDC.getCopyOfContextMap();
        List<CompletableFuture<Void>> deliveries = new ArrayList<>();
        for (Webhook webhook : targets) {
            Runnable task = () -> withContext(context, () -> deliver(webhook, event));
            try {
                deliveries.add(CompletableFuture.runAsync(task, executor));
            } catch (RejectedExecutionException e) {
                task.run();
            }
        }
        CompletableFuture.allOf(deliveries.toArray(CompletableFuture[]::new)).join();
    }

    private static void withContext(Map<String, String> context, Runnable action) {
        Map<String, String> previous = MDC.getCopyOfContextMap();
        if (context == null) {
            MDC.clear();
        } else {
            MDC.setContextMap(context);
        }
        try {
            action.run();
        } finally {
            if (previous == null) {
                MDC.clear();
            } else {
                MDC.setContextMap(previous);
            }
        }
    }

    private void deliver(Webhook webhook, SchemaEvent event) {
        try {
            retryTemplate.execute(context -> {
                sender.send(webhook.targetUrl(), event);
                return null;
            });
            onSuccess(webhook, event);
        } catch (RuntimeException e) {
            onFailure(webhook, event, e);
        }
    }

    private void onSuccess(Webhook webhook, SchemaEvent event) {
        LOG.atInfo()
                .addKeyValue("eventId", event.eventId())
                .addKeyValue("eventType", event.eventType())
                .addKeyValue("webhookId", webhook.webhookId().toString())
                .log("Schema event delivered");
        if (webhook.failureCount() != 0) {
            safely(() -> webhooks.updateFailureCount(webhook.webhookId(), 0), webhook);
        }
    }

    private void onFailure(Webhook webhook, SchemaEvent event, RuntimeException cause) {
        int failures = webhook.failureCount() + 1;
        LOG.atWarn()
                .addKeyValue("eventId", event.eventId())
                .addKeyValue("eventType", event.eventType())
                .addKeyValue("webhookId", webhook.webhookId().toString())
                .addKeyValue("failureCount", failures)
                .addKeyValue("reason", cause.getClass().getSimpleName() + ": " + cause.getMessage())
                .log("Schema event not delivered after all attempts");
        if (failures >= maxFailures) {
            safely(() -> webhooks.delete(webhook.webhookId()), webhook);
            LOG.atWarn()
                    .addKeyValue("webhookId", webhook.webhookId().toString())
                    .log("Webhook subscription deleted after repeated delivery failures");
        } else {
            safely(() -> webhooks.updateFailureCount(webhook.webhookId(), failures), webhook);
        }
    }

    private static void safely(Runnable action, Webhook webhook) {
        try {
            action.run();
        } catch (RuntimeException e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("webhookId", webhook.webhookId().toString())
                    .log("Could not store the delivery outcome of a webhook subscription");
        }
    }
}
