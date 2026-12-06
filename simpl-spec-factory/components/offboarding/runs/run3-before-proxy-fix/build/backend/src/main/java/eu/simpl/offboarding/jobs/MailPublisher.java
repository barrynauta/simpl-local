package eu.simpl.offboarding.jobs;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.store.Store;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/** Publishes the plain EmailNotification on topic notifications (decision 6, AD-13, E105, D127 header). */
@Component
public class MailPublisher implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(MailPublisher.class);
    private final OffboardingProperties props;
    private final JsonMapper mapper;
    private Producer<String, String> producer;

    public MailPublisher(OffboardingProperties props, JsonMapper mapper) {
        this.props = props;
        this.mapper = mapper;
    }

    synchronized Producer<String, String> producer() {
        if (producer == null) {
            Properties p = new Properties();
            p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, props.kafkaBootstrap());
            p.put(ProducerConfig.ACKS_CONFIG, "all");
            p.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 5000);
            p.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 5000);
            p.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 10000);
            p.put(ProducerConfig.LINGER_MS_CONFIG, 0);
            p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            producer = new KafkaProducer<>(p);
        }
        return producer;
    }

    /** True when Kafka acknowledged the message (SENT, m35). */
    public boolean publish(Store.Mail m) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("channel", "email");
        msg.put("to", m.recipient());
        msg.put("subject", m.subject());
        msg.put("message", m.body());
        ProducerRecord<String, String> rec = new ProducerRecord<>(props.kafkaTopic(), m.offboardingId(),
                mapper.writeValueAsString(msg));
        String correlation = m.correlationId() == null ? m.offboardingId() : m.correlationId();
        rec.headers().add("correlationId", correlation.getBytes(StandardCharsets.UTF_8));
        try {
            producer().send(rec).get(15, TimeUnit.SECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            LOG.warn("Kafka unavailable, the e-mail stays queued: {}", e.toString());
            return false;
        }
    }

    @Override
    public synchronized void close() {
        if (producer != null) {
            producer.close(java.time.Duration.ofSeconds(5));
        }
    }
}
