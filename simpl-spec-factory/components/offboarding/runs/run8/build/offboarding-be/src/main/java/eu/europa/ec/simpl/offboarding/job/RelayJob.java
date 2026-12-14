package eu.europa.ec.simpl.offboarding.job;

import eu.europa.ec.simpl.offboarding.client.CallContext;
import eu.europa.ec.simpl.offboarding.config.DomainClock;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.store.OutboxStore;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.extern.log4j.Log4j2;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Publishes queued e-mails from the outbox to the notifications topic (AD-13, decision 6): the plain published
 * EmailNotification, headers eventId (D140), correlationId (D127) and traceparent (D139). At least once.
 */
@Log4j2
@Component
public class RelayJob {

    private final OutboxStore outbox;
    private final KafkaTemplate<String, String> kafka;
    private final DomainClock clock;
    private final OffboardingProperties properties;
    private final String topic;
    private final JsonMapper json = JsonMapper.builder().build();

    public RelayJob(
            OutboxStore outbox,
            KafkaTemplate<String, String> kafka,
            DomainClock clock,
            OffboardingProperties properties,
            @Value("${offboarding.notification-topic:notifications}") String topic) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.clock = clock;
        this.properties = properties;
        this.topic = topic;
    }

    /** Relays until a short batch; returns the number published. */
    public int run() {
        int total = 0;
        while (true) {
            int[] sent = {0};
            int claimed = outbox.relay(properties.relayBatchSize(), clock.instant(), queued -> {
                boolean ok = publish(queued);
                if (ok) {
                    sent[0]++;
                }
                return ok;
            });
            total += sent[0];
            if (claimed < properties.relayBatchSize() || sent[0] == 0) {
                return total;
            }
        }
    }

    boolean publish(OutboxStore.Queued q) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("channel", "email");
        payload.put("to", q.recipient());
        payload.put("subject", q.subject());
        payload.put("message", q.message());
        ProducerRecord<String, String> record =
                new ProducerRecord<>(topic, q.attemptId().toString(), json.writeValueAsString(payload));
        record.headers().add("eventId", q.eventId().toString().getBytes(StandardCharsets.UTF_8));
        if (q.correlationId() != null) {
            record.headers().add(CallContext.CORRELATION_ID, q.correlationId().getBytes(StandardCharsets.UTF_8));
        }
        if (q.traceparent() != null) {
            record.headers().add("traceparent", q.traceparent().getBytes(StandardCharsets.UTF_8));
        }
        try {
            kafka.send(record).get(properties.callTimeout().toMillis(), TimeUnit.MILLISECONDS);
            log.info("E-mail of attempt {} published (event {})", q.attemptId(), q.eventId());
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            log.warn("E-mail of attempt {} not published; retried later: {}", q.attemptId(), e.toString());
            return false;
        }
    }
}
