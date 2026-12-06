package eu.simpl.offboarding.service;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.store.Json;
import eu.simpl.offboarding.store.OffboardingStore;
import eu.simpl.offboarding.store.Records.QueuedEmail;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Transactional outbox relay (AD-13, C13): publishes every QUEUED e-mail as the plain EmailNotification on the
 * topic notifications, at least once, then marks it SENT and deletes recipient and body (m24).
 */
@Component
public class OutboxRelay {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxRelay.class);
    private static final long JOB_KEY = 7_301_001L;

    private final OffboardingStore store;
    private final OffboardingProperties props;
    private final Producer<String, String> producer;
    private final ExecutorService trigger = Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());
    private final Counter runs;
    private final Counter items;
    private final Counter failures;

    public OutboxRelay(OffboardingStore store, OffboardingProperties props, MeterRegistry meters) {
        this.store = store;
        this.props = props;
        Properties p = new Properties();
        p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, props.kafkaBootstrap());
        p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        p.put(ProducerConfig.ACKS_CONFIG, "all");
        p.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, "5000");
        p.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, "5000");
        p.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, "10000");
        p.put(ProducerConfig.LINGER_MS_CONFIG, "0");
        p.put(ProducerConfig.RECONNECT_BACKOFF_MAX_MS_CONFIG, "2000");
        this.producer = new KafkaProducer<>(p);
        this.runs = Counter.builder("offboarding.job.runs").tag("job", "outbox").register(meters);
        this.items = Counter.builder("offboarding.job.items").tag("job", "outbox").register(meters);
        this.failures = Counter.builder("offboarding.job.failures").tag("job", "outbox").register(meters);
    }

    /** Runs the relay soon, without waiting for the next interval. */
    public void trigger() {
        trigger.execute(this::runQuietly);
    }

    @Scheduled(fixedDelayString = "${offboarding.jobs.outbox-interval}", initialDelayString = "PT5S")
    public void scheduled() {
        runQuietly();
    }

    private synchronized void runQuietly() {
        try {
            runs.increment();
            store.runExclusive(JOB_KEY, this::publishQueued);
        } catch (RuntimeException e) {
            failures.increment();
            LOG.warn("outbox relay run failed: {}", e.getClass().getSimpleName());
        }
    }

    private void publishQueued() {
        for (QueuedEmail mail : store.queuedEmails(50)) {
            Map<String, Object> message = new LinkedHashMap<>();
            message.put("channel", "email");
            message.put("to", mail.recipient());
            message.put("subject", mail.subject());
            message.put("message", mail.body());
            try {
                producer.send(new ProducerRecord<>(props.kafkaTopic(), mail.participantId().toString(),
                        Json.write(message))).get(15, TimeUnit.SECONDS);
            } catch (Exception e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                failures.increment();
                LOG.warn("e-mail of attempt {} not published yet: {}", mail.attemptId(), e.getClass().getSimpleName());
                return;
            }
            store.markSent(mail.attemptId());
            items.increment();
        }
    }

    @PreDestroy
    public void close() {
        trigger.shutdown();
        producer.close(java.time.Duration.ofSeconds(5));
    }
}
