package eu.europa.ec.simpl.offboarding.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import eu.europa.ec.simpl.offboarding.store.OutboxRow;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unchecked")
class OutboxRelayServiceTest {

    private static final UUID ATTEMPT_ID = UUID.randomUUID();
    private static final UUID PARTICIPANT_ID = UUID.randomUUID();
    private static final UUID EVENT_ID = UUID.randomUUID();

    @Mock
    private OffboardingStore store;

    @Mock
    private KafkaTemplate<String, String> kafka;

    @Mock
    private ObjectMapper mapper;

    @Mock
    private Metrics metrics;

    private final OffboardingProperties props = new OffboardingProperties();

    private OutboxRelayService service() {
        return new OutboxRelayService(store, kafka, mapper, props, metrics);
    }

    private static OutboxRow row() {
        return new OutboxRow(ATTEMPT_ID, PARTICIPANT_ID, "QUEUED", "a@example.com", "subject", "body", EVENT_ID);
    }

    @Test
    void relay_whenQueueEmpty_returns() {
        when(store.findQueuedOutbox(0, 100)).thenReturn(List.of());

        service().relay();

        verify(metrics).jobRun("relay");
        verifyNoInteractions(kafka);
        verify(store, never()).markOutboxSent(any());
    }

    @Test
    void relay_whenStoreDown_marksJobFailure() {
        when(store.findQueuedOutbox(0, 100)).thenThrow(new DataAccessException("down") {});

        service().relay();

        verify(metrics).jobFailure("relay");
        verifyNoInteractions(kafka);
    }

    @Test
    void relay_whenPublishSucceeds_marksSent() throws Exception {
        when(store.findQueuedOutbox(0, 100)).thenReturn(List.of(row()));
        when(mapper.writeValueAsString(any())).thenReturn("{}");
        CompletableFuture<SendResult<String, String>> future = CompletableFuture.completedFuture(null);
        when(kafka.send(any(ProducerRecord.class))).thenReturn(future);

        service().relay();

        verify(store).markOutboxSent(ATTEMPT_ID);
        verify(metrics).jobItem("relay");
    }

    @Test
    void relay_whenSerialisationFails_marksJobFailure() throws Exception {
        when(store.findQueuedOutbox(0, 100)).thenReturn(List.of(row()));
        when(mapper.writeValueAsString(any())).thenThrow(new RuntimeException("boom"));

        service().relay();

        verify(metrics).jobFailure("relay");
        verifyNoInteractions(kafka);
        verify(store, never()).markOutboxSent(any());
    }

    @Test
    void relay_whenSendFails_marksJobFailure() throws Exception {
        when(store.findQueuedOutbox(0, 100)).thenReturn(List.of(row()));
        when(mapper.writeValueAsString(any())).thenReturn("{}");
        CompletableFuture<SendResult<String, String>> future = new CompletableFuture<>();
        future.completeExceptionally(new RuntimeException("send failed"));
        when(kafka.send(any(ProducerRecord.class))).thenReturn(future);

        service().relay();

        verify(metrics).jobFailure("relay");
        verify(store, never()).markOutboxSent(any());
    }

    @Test
    void relay_whenPageFull_advancesToNextPage() throws Exception {
        List<OutboxRow> page = IntStream.range(0, 100)
                .mapToObj(i -> new OutboxRow(
                        UUID.randomUUID(), PARTICIPANT_ID, "QUEUED", "a@example.com", "s", "b", UUID.randomUUID()))
                .toList();
        when(store.findQueuedOutbox(0, 100)).thenReturn(page);
        when(store.findQueuedOutbox(100, 100)).thenReturn(List.of());
        when(mapper.writeValueAsString(any())).thenReturn("{}");
        CompletableFuture<SendResult<String, String>> future = CompletableFuture.completedFuture(null);
        when(kafka.send(any(ProducerRecord.class))).thenReturn(future);

        service().relay();

        verify(store).findQueuedOutbox(100, 100);
        verify(store, times(100)).markOutboxSent(any());
    }

    @Test
    void relay_whenPageFullOfFailingRows_doesNotBlockTheNextPage() throws Exception {
        List<OutboxRow> page = IntStream.range(0, 100)
                .mapToObj(i -> new OutboxRow(
                        UUID.randomUUID(), PARTICIPANT_ID, "QUEUED", "a@example.com", "s", "b", UUID.randomUUID()))
                .toList();
        when(store.findQueuedOutbox(0, 100)).thenReturn(page);
        when(store.findQueuedOutbox(100, 100)).thenReturn(List.of());
        when(mapper.writeValueAsString(any())).thenThrow(new RuntimeException("boom"));

        service().relay();

        verify(store).findQueuedOutbox(100, 100);
        verify(metrics, times(100)).jobFailure("relay");
    }
}
