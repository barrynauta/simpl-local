package eu.europa.ec.simpl.schemamanager.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.store.WebhookRepository;
import eu.europa.ec.simpl.schemamanager.support.StubServer;
import eu.europa.ec.simpl.schemamanager.support.TestProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class WebhookEventDispatcherTest {

    private final StubServer stub = new StubServer();
    private final WebhookRepository repository = mock(WebhookRepository.class);
    private final SimpleMeterRegistry metrics = new SimpleMeterRegistry();
    private final WebhookEventDispatcher dispatcher = new WebhookEventDispatcher(
            repository,
            TestProperties.with(stub.baseUrl(), "http://127.0.0.1:1/schemas", 2, false),
            metrics,
            new ObjectMapper().registerModule(new JavaTimeModule()));

    @AfterEach
    void stop() {
        stub.close();
    }

    private static SchemaEvent event(SchemaEventType type) {
        return new SchemaEvent(
                "e1",
                type,
                "2026-12-13T00:00:00Z",
                new SchemaEvent.Data(
                        new SchemaEvent.SchemaData("N", "u", "t", "d", "Data", "RESOURCE", "PUBLISHED"),
                        new SchemaEvent.VersionData("u/1", "1", "c", "2026-12-13T00:00:00Z")));
    }

    private double count(String type, String outcome) {
        return metrics.get("schema_manager_webhook_deliveries")
                .tag("event_type", type)
                .tag("outcome", outcome)
                .counter()
                .count();
    }

    @Test
    void countersExistAtZeroForEveryLabel() {
        for (SchemaEventType type : SchemaEventType.values()) {
            assertThat(count(type.name(), "success")).isZero();
            assertThat(count(type.name(), "failure")).isZero();
        }
    }

    @Test
    void retriesThenSucceedsAndResetsFailures() {
        stub.on("POST", "/ok", StubServer.Answer.json(200, "{}")).failFirst("POST", "/ok", 2);
        Webhook webhook = new Webhook("w1", stub.baseUrl() + "/ok", List.of(SchemaEventType.SchemaPublished), 4);
        Webhook other = new Webhook("w2", stub.baseUrl() + "/other", List.of(SchemaEventType.SchemaRevoked), 0);
        when(repository.findAll()).thenReturn(List.of(webhook, other));
        dispatcher.publish(event(SchemaEventType.SchemaPublished));
        assertThat(stub.requests("POST", "/ok")).hasSize(3);
        assertThat(stub.requests("POST", "/other")).isEmpty();
        assertThat(stub.requests("POST", "/ok")
                        .get(0)
                        .headers()
                        .get("Content-type")
                        .get(0))
                .startsWith("application/json");
        verify(repository).recordSuccess("w1");
        assertThat(count("SchemaPublished", "success")).isEqualTo(1);
    }

    @Test
    void subscriptionsAreServedInParallel() {
        stub.on("POST", "/slow", new StubServer.Answer(200, "application/json", "{}", 700));
        List<Webhook> many = java.util.stream.IntStream.range(0, 6)
                .mapToObj(i ->
                        new Webhook("w" + i, stub.baseUrl() + "/slow", List.of(SchemaEventType.SchemaPublished), 0))
                .toList();
        when(repository.findAll()).thenReturn(many);
        long start = System.nanoTime();
        dispatcher.publish(event(SchemaEventType.SchemaPublished));
        long millis = (System.nanoTime() - start) / 1_000_000;
        assertThat(stub.requests("POST", "/slow")).hasSize(6);
        assertThat(millis).isLessThan(6 * 700);
        assertThat(count("SchemaPublished", "success")).isEqualTo(6);
    }

    @Test
    void failingSubscriptionIsDeletedAtTheLimit() {
        stub.on("POST", "/bad", StubServer.Answer.json(500, "{}"));
        Webhook webhook = new Webhook("w1", stub.baseUrl() + "/bad", List.of(SchemaEventType.SchemaRevoked), 1);
        when(repository.findAll()).thenReturn(List.of(webhook));
        when(repository.recordFailure("w1")).thenReturn(1, 2);
        dispatcher.publish(event(SchemaEventType.SchemaRevoked));
        verify(repository, never()).delete("w1");
        dispatcher.publish(event(SchemaEventType.SchemaRevoked));
        verify(repository).delete("w1");
        assertThat(stub.requests("POST", "/bad")).hasSize(6);
        assertThat(count("SchemaRevoked", "failure")).isEqualTo(2);
    }

    @Test
    void storeProblemsDoNotEscape() {
        when(repository.findAll()).thenThrow(new IllegalStateException("store down"));
        dispatcher.publish(event(SchemaEventType.SchemaPublished));
        Webhook webhook = new Webhook("w1", "http://127.0.0.1:1/x", List.of(SchemaEventType.SchemaPublished), 0);
        doReturn(List.of(webhook)).when(repository).findAll();
        when(repository.recordFailure("w1")).thenThrow(new IllegalStateException("store down"));
        dispatcher.publish(event(SchemaEventType.SchemaPublished));
        assertThat(count("SchemaPublished", "failure")).isEqualTo(1);
    }
}
