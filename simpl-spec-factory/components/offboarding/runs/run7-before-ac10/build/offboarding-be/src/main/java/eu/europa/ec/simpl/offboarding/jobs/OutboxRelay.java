package eu.europa.ec.simpl.offboarding.jobs;

import eu.europa.ec.simpl.offboarding.client.TraceHeaders;
import eu.europa.ec.simpl.offboarding.observability.JobMetrics;
import eu.europa.ec.simpl.offboarding.service.Stores;
import eu.europa.ec.simpl.offboarding.service.Stores.OutboxEntry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Publishes queued e-mails as the plain EmailNotification on topic notifications (AD-13, decision 6), at least once
 * (C13), with the headers eventId (D140), correlationId (D127) and traceparent (D139). Pages through the whole backlog
 * ordered by last try: every entry gets its turn each round (REG-005).
 */
@RequiredArgsConstructor
public class OutboxRelay {
    static final String JOB = "relay";
    static final int PAGE = 50;
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final Stores.Outbox outbox;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;
    private final JobMetrics metrics;
    private final Duration sendTimeout;

    public int runRound() {
        metrics.run(JOB);
        Instant roundStart = Instant.now();
        int sent = 0;
        List<OutboxEntry> page = outbox.queued(roundStart, PAGE);
        while (!page.isEmpty()) {
            for (OutboxEntry entry : page) {
                sent += publish(entry) ? 1 : 0;
            }
            page = outbox.queued(roundStart, PAGE);
        }
        metrics.items(JOB, sent);
        return sent;
    }

    boolean publish(OutboxEntry entry) {
        try {
            ProducerRecord<String, String> record =
                    new ProducerRecord<>(topic, entry.attemptId().toString(), message(entry));
            record.headers().add("eventId", bytes(entry.eventId().toString()));
            record.headers().add("correlationId", bytes(entry.correlationId() == null ? "" : entry.correlationId()));
            record.headers().add(TraceHeaders.TRACEPARENT, bytes(TraceHeaders.traceparent()));
            kafka.send(record).get(sendTimeout.toMillis(), TimeUnit.MILLISECONDS);
            outbox.markSent(entry.attemptId(), Instant.now());
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            outbox.markFailed(entry.attemptId(), Instant.now());
            return false;
        } catch (Exception e) {
            metrics.failure(JOB, entry.attemptId().toString(), String.valueOf(e.getMessage()));
            outbox.markFailed(entry.attemptId(), Instant.now());
            return false;
        }
    }

    static String message(OutboxEntry entry) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("channel", "email");
        message.put("to", entry.recipient());
        message.put("subject", entry.subject());
        message.put("message", entry.body());
        return JSON.writeValueAsString(message);
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}
