package eu.europa.ec.simpl.offboarding.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.events.notification.v1.EmailNotification;
import eu.europa.ec.simpl.events.notification.v1.NotificationChannel;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.observability.TraceContext;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import eu.europa.ec.simpl.offboarding.store.OutboxRow;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Relays every QUEUED outbox entry to the notifications topic and marks it SENT (OB-R12, m24, C13).
 * At least once: a crash between the send and the SENT mark publishes a duplicate, traced by the
 * eventId header and the attempt id in the body.
 */
@Service
public class OutboxRelayService {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayService.class);
    private static final int PAGE = 100;

    private final OffboardingStore store;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;
    private final OffboardingProperties props;
    private final Metrics metrics;

    public OutboxRelayService(
            OffboardingStore store,
            KafkaTemplate<String, String> kafka,
            ObjectMapper mapper,
            OffboardingProperties props,
            Metrics metrics) {
        this.store = store;
        this.kafka = kafka;
        this.mapper = mapper;
        this.props = props;
        this.metrics = metrics;
    }

    @Scheduled(fixedDelayString = "${offboarding.outbox-relay-interval}")
    @SchedulerLock(name = "offboarding-relay", lockAtMostFor = "PT30S", lockAtLeastFor = "PT0S")
    public void relay() {
        try (var scope = TraceContext.startJob()) {
            metrics.jobRun("relay");
            int offset = 0;
            while (true) {
                List<OutboxRow> queued;
                try {
                    queued = store.findQueuedOutbox(offset, PAGE);
                } catch (DataAccessException e) {
                    metrics.jobFailure("relay");
                    log.warn("Relay could not read the outbox", e);
                    return;
                }
                if (queued.isEmpty()) {
                    return;
                }
                for (OutboxRow row : queued) {
                    relay(row, scope.correlationId(), scope.traceparent());
                }
                if (queued.size() < PAGE) {
                    return;
                }
                offset += queued.size();
            }
        }
    }

    private void relay(OutboxRow row, String correlationId, String traceparent) {
        EmailNotification message = new EmailNotification();
        message.setChannel(NotificationChannel.EMAIL);
        message.setTo(row.recipient());
        message.setSubject(row.subject());
        message.setMessage(row.body());

        String json;
        try {
            json = mapper.writeValueAsString(message);
        } catch (Exception e) {
            metrics.jobFailure("relay");
            log.warn("Relay could not serialise the message for attempt {}", row.attemptId(), e);
            return;
        }

        ProducerRecord<String, String> record = new ProducerRecord<>(props.getKafkaTopic(), json);
        record.headers().add("eventId", row.eventId().toString().getBytes(StandardCharsets.UTF_8));
        record.headers().add("correlationId", correlationId.getBytes(StandardCharsets.UTF_8));
        record.headers().add("traceparent", traceparent.getBytes(StandardCharsets.UTF_8));
        try {
            kafka.send(record).get(props.getCallTimeout().toMillis(), TimeUnit.MILLISECONDS);
            store.markOutboxSent(row.attemptId());
            metrics.jobItem("relay");
        } catch (Exception e) {
            metrics.jobFailure("relay");
            log.warn("Relay could not publish the message for attempt {}", row.attemptId(), e);
        }
    }
}
