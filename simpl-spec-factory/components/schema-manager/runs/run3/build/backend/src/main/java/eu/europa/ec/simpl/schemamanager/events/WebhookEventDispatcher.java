package eu.europa.ec.simpl.schemamanager.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.config.CorrelationId;
import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.store.WebhookRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Delivers schema events to webhook subscriptions (D24): one HTTP POST per matching subscription, up
 * to three attempts with exponential backoff (1 s, factor 1.5), connect timeout 2 s, read timeout
 * 30 s. A delivery that fails after all attempts counts as one failure of the subscription; the
 * subscription is deleted after ten consecutive failures and a success resets the count. Redirects
 * are not followed.
 */
@Component
public class WebhookEventDispatcher implements SchemaEventPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(WebhookEventDispatcher.class);

    private final WebhookRepository webhooks;
    private final RestClient client;
    private final RetryTemplate retryTemplate;
    private final int maxFailures;
    private final ObjectMapper json;
    private final Map<SchemaEventType, Counter> delivered = new EnumMap<>(SchemaEventType.class);
    private final Map<SchemaEventType, Counter> failed = new EnumMap<>(SchemaEventType.class);

    public WebhookEventDispatcher(
            WebhookRepository webhooks,
            SchemaManagerProperties properties,
            MeterRegistry meterRegistry,
            ObjectMapper json) {
        this.webhooks = webhooks;
        this.json = json;
        SchemaManagerProperties.Webhooks settings = properties.webhooks();
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(settings.connectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(settings.readTimeout());
        this.client = RestClient.builder().requestFactory(requestFactory).build();
        this.retryTemplate = retryTemplate(settings);
        this.maxFailures = settings.maxFailures();
        for (SchemaEventType type : SchemaEventType.values()) {
            delivered.put(type, counter(meterRegistry, type, "success"));
            failed.put(type, counter(meterRegistry, type, "failure"));
        }
    }

    private static Counter counter(MeterRegistry registry, SchemaEventType type, String outcome) {
        return Counter.builder("schema_manager_webhook_deliveries")
                .description("Schema event deliveries to webhook subscriptions")
                .tag("event_type", type.name())
                .tag("outcome", outcome)
                .register(registry);
    }

    static RetryTemplate retryTemplate(SchemaManagerProperties.Webhooks settings) {
        ExponentialBackOffPolicy backOff = new ExponentialBackOffPolicy();
        backOff.setInitialInterval(settings.initialBackoff().toMillis());
        backOff.setMultiplier(settings.backoffMultiplier());
        RetryTemplate template = new RetryTemplate();
        template.setBackOffPolicy(backOff);
        template.setRetryPolicy(new SimpleRetryPolicy(settings.maxAttempts()));
        template.setThrowLastExceptionOnExhausted(true);
        return template;
    }

    @Override
    public void publish(SchemaEvent event) {
        List<Webhook> subscriptions;
        try {
            subscriptions = webhooks.findAll().stream()
                    .filter(webhook -> webhook.receives(event.eventType()))
                    .toList();
        } catch (RuntimeException e) {
            LOG.error("Could not read webhook subscriptions for event {}", event.eventId(), e);
            return;
        }
        byte[] payload;
        try {
            payload = json.writeValueAsBytes(event);
        } catch (JsonProcessingException e) {
            LOG.error("Could not write event {}", event.eventId(), e);
            return;
        }
        // Synchronous (D24): the answer waits until every subscription has its attempts. The subscriptions
        // are served in parallel, so that slow or dead receivers do not add up.
        if (subscriptions.size() == 1) {
            deliver(subscriptions.get(0), event, payload);
            return;
        }
        Map<String, String> context = MDC.getCopyOfContextMap();
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Callable<Void>> tasks = subscriptions.stream()
                    .<Callable<Void>>map(webhook -> () -> {
                        if (context != null) {
                            MDC.setContextMap(context);
                        }
                        try {
                            deliver(webhook, event, payload);
                        } finally {
                            MDC.clear();
                        }
                        return null;
                    })
                    .toList();
            pool.invokeAll(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.warn("Delivery of event {} was interrupted", event.eventId());
        }
    }

    private void deliver(Webhook webhook, SchemaEvent event, byte[] payload) {
        try {
            retryTemplate.execute(context -> {
                send(webhook, payload);
                return Boolean.TRUE;
            });
            delivered.get(event.eventType()).increment();
            LOG.info("Delivered event {} ({}) to webhook {}", event.eventId(), event.eventType(), webhook.webhookId());
            recordSuccess(webhook);
        } catch (RuntimeException e) {
            failed.get(event.eventType()).increment();
            LOG.warn(
                    "Delivery of event {} ({}) to webhook {} failed after all attempts",
                    event.eventId(),
                    event.eventType(),
                    webhook.webhookId(),
                    e);
            recordFailure(webhook);
        }
    }

    private void send(Webhook webhook, byte[] payload) {
        // A fixed Content-Length rather than a chunked body, so that simple receivers read the event.
        client.post()
                .uri(URI.create(webhook.targetUrl()))
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.ALL)
                .contentLength(payload.length)
                .header(CorrelationId.HEADER, CorrelationId.current())
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    private void recordSuccess(Webhook webhook) {
        try {
            if (webhook.failureCount() > 0) {
                webhooks.recordSuccess(webhook.webhookId());
            }
        } catch (RuntimeException e) {
            LOG.error("Could not reset the failure count of webhook {}", webhook.webhookId(), e);
        }
    }

    private void recordFailure(Webhook webhook) {
        try {
            int failures = webhooks.recordFailure(webhook.webhookId());
            if (failures >= maxFailures) {
                webhooks.delete(webhook.webhookId());
                LOG.warn("Deleted webhook {} after {} failed deliveries", webhook.webhookId(), failures);
            }
        } catch (RuntimeException e) {
            LOG.error("Could not record the failed delivery of webhook {}", webhook.webhookId(), e);
        }
    }
}
