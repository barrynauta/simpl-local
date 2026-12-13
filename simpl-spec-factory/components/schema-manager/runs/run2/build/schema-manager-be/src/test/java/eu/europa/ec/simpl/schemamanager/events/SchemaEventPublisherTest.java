package eu.europa.ec.simpl.schemamanager.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.store.WebhookRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.retry.support.RetryTemplate;

/** D24 delivery rules with a fake sender. */
class SchemaEventPublisherTest {

    private final WebhookRepository repository = mock(WebhookRepository.class);
    private final WebhookSender sender = mock(WebhookSender.class);
    private final RetryTemplate retry = RetryTemplate.builder()
            .maxAttempts(3)
            .fixedBackoff(1)
            .retryOn(RuntimeException.class)
            .build();
    private final SchemaEventPublisher publisher = new SchemaEventPublisher(repository, sender, retry, 10);

    private static SchemaEvent event(SchemaEventType type) {
        Instant now = Instant.now();
        Schema schema =
                new Schema("DataOne", SchemaType.RESOURCE, "Data", "t", "d", SchemaStatus.PUBLISHED, 1, now, now);
        SchemaVersion version = new SchemaVersion("DataOne", SchemaType.RESOURCE, 1, "c", now, "urn:g");
        return SchemaEvent.of(
                type, schema, version, "http://h/v1/schemas/DataOne", "http://h/v1/schemas/DataOne/1", now);
    }

    private static Webhook hook(int failures, SchemaEventType... types) {
        return new Webhook(UUID.randomUUID(), "https://h.example/" + UUID.randomUUID(), List.of(types), failures);
    }

    @Test
    void deliversOnlyToSubscribersOfTheType() {
        Webhook published = hook(0, SchemaEventType.SCHEMA_PUBLISHED);
        Webhook revoked = hook(0, SchemaEventType.SCHEMA_REVOKED);
        when(repository.findAll()).thenReturn(List.of(published, revoked));
        SchemaEvent event = event(SchemaEventType.SCHEMA_PUBLISHED);
        publisher.publish(event);
        verify(sender).send(published.targetUrl(), event);
        verify(sender, never()).send(eq(revoked.targetUrl()), any());
        assertThat(event.data().schema().name()).isEqualTo("DataOne");
    }

    @Test
    void retriesThreeTimesThenCountsAFailure() {
        Webhook webhook = hook(4, SchemaEventType.SCHEMA_PUBLISHED);
        when(repository.findAll()).thenReturn(List.of(webhook));
        doThrow(new IllegalStateException("down")).when(sender).send(any(), any());
        publisher.publish(event(SchemaEventType.SCHEMA_PUBLISHED));
        verify(sender, times(3)).send(any(), any());
        verify(repository).updateFailureCount(webhook.webhookId(), 5);
    }

    @Test
    void tenthFailureDeletesAndSuccessResets() {
        Webhook dying = hook(9, SchemaEventType.SCHEMA_REVOKED);
        when(repository.findAll()).thenReturn(List.of(dying));
        doThrow(new IllegalStateException("down")).when(sender).send(any(), any());
        publisher.publish(event(SchemaEventType.SCHEMA_REVOKED));
        verify(repository).delete(dying.webhookId());

        WebhookRepository other = mock(WebhookRepository.class);
        WebhookSender ok = mock(WebhookSender.class);
        Webhook recovering = hook(3, SchemaEventType.SCHEMA_REVOKED);
        when(other.findAll()).thenReturn(List.of(recovering));
        new SchemaEventPublisher(other, ok, retry, 10).publish(event(SchemaEventType.SCHEMA_REVOKED));
        verify(other).updateFailureCount(recovering.webhookId(), 0);
    }

    @Test
    void storeFailuresNeverEscape() {
        when(repository.findAll()).thenThrow(new IllegalStateException("store down"));
        publisher.publish(event(SchemaEventType.SCHEMA_PUBLISHED));
        verify(sender, never()).send(any(), any());

        WebhookRepository broken = mock(WebhookRepository.class);
        Webhook webhook = hook(1, SchemaEventType.SCHEMA_PUBLISHED);
        when(broken.findAll()).thenReturn(List.of(webhook));
        doThrow(new IllegalStateException("store down")).when(broken).updateFailureCount(any(), anyInt());
        WebhookSender failing = mock(WebhookSender.class);
        doThrow(new IllegalStateException("down")).when(failing).send(any(), any());
        new SchemaEventPublisher(broken, failing, retry, 10).publish(event(SchemaEventType.SCHEMA_PUBLISHED));
    }

    @Test
    void subscribersAreServedInParallelAndAllAreAwaited() {
        Webhook first = hook(0, SchemaEventType.SCHEMA_PUBLISHED);
        Webhook second = hook(0, SchemaEventType.SCHEMA_PUBLISHED);
        Webhook third = hook(0, SchemaEventType.SCHEMA_PUBLISHED);
        when(repository.findAll()).thenReturn(List.of(first, second, third));
        java.util.concurrent.atomic.AtomicInteger delivered = new java.util.concurrent.atomic.AtomicInteger();
        WebhookSender slow = (url, event) -> {
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            delivered.incrementAndGet();
        };
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(4);
        try {
            long start = System.nanoTime();
            new SchemaEventPublisher(repository, slow, retry, 10, pool)
                    .publish(event(SchemaEventType.SCHEMA_PUBLISHED));
            long millis = (System.nanoTime() - start) / 1_000_000;
            assertThat(delivered.get()).isEqualTo(3);
            assertThat(millis).isLessThan(800);
        } finally {
            pool.shutdownNow();
        }
        java.util.concurrent.Executor rejecting = task -> {
            throw new java.util.concurrent.RejectedExecutionException("full");
        };
        delivered.set(0);
        new SchemaEventPublisher(repository, slow, retry, 10, rejecting)
                .publish(event(SchemaEventType.SCHEMA_PUBLISHED));
        assertThat(delivered.get()).isEqualTo(3);
    }
}
