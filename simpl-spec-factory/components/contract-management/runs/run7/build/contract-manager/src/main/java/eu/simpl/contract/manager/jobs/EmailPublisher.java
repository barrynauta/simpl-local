package eu.simpl.contract.manager.jobs;

import com.fasterxml.uuid.Generators;
import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.Correlation;
import eu.simpl.contract.manager.config.Settings;
import eu.simpl.contract.manager.neighbour.Neighbours;
import eu.simpl.contract.manager.service.Metrics;
import eu.simpl.contract.manager.store.ContractStore;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * The email notification of D20 after a REJECTED Provider-side validation: recipient from the participant directory,
 * EmailNotification on Kafka in CloudEvents 1.0.2 binary mode. The validation result never changes because of it.
 */
@Component
public class EmailPublisher {
    public static final String SUBJECT = "Usage contract offer could not be validated";
    private static final Logger LOG = LoggerFactory.getLogger(EmailPublisher.class);
    private final KafkaTemplate<String, String> kafka;
    private final Neighbours neighbours;
    private final ContractStore store;
    private final Settings settings;
    private final ObjectMapper mapper;
    private final Metrics metrics;

    public EmailPublisher(
            KafkaTemplate<String, String> kafka,
            Neighbours neighbours,
            ContractStore store,
            Settings settings,
            ObjectMapper mapper,
            Metrics metrics) {
        this.kafka = kafka;
        this.neighbours = neighbours;
        this.store = store;
        this.settings = settings;
        this.mapper = mapper;
        this.metrics = metrics;
    }

    public static String message(String contractNegotiationId, String reason) {
        return "The signed usage contract offer for contract negotiation " + contractNegotiationId
                + " could not be validated by the Provider. Reason: " + reason
                + ". The contract establishment cannot continue with this signed offer.";
    }

    public void publish(String contractNegotiationId, String rejectionReason) {
        String consumerId =
                store.find(contractNegotiationId).map(c -> c.consumerId).orElse(null);
        Optional<String> email;
        try {
            email = consumerId == null ? Optional.empty() : neighbours.participantEmail(consumerId);
        } catch (RuntimeException e) {
            email = Optional.empty();
        }
        if (email.isEmpty()) {
            metrics.email("failed").increment();
            LOG.atError()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("no email address for the Consumer; email notification not published");
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("channel", "EMAIL");
        data.put("to", List.of(email.get()));
        data.put("cc", List.of());
        data.put("subject", SUBJECT);
        data.put("message", message(contractNegotiationId, rejectionReason));
        ProducerRecord<String, String> rec = new ProducerRecord<>(
                settings.notificationTopic, contractNegotiationId, mapper.writeValueAsString(data));
        header(rec, "ce_id", Generators.timeBasedEpochGenerator().generate().toString());
        header(rec, "ce_source", "contract-manager");
        header(rec, "ce_type", "eu.simpl.contract.notification.email.v1");
        header(rec, "ce_specversion", "1.0");
        header(rec, "ce_time", Times.format(Times.now()));
        header(rec, "ce_correlationid", Correlation.current());
        header(rec, "content-type", "application/json");
        try {
            kafka.send(rec).get(35, TimeUnit.SECONDS);
            metrics.email("sent").increment();
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("email notification handed over to the broker");
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            metrics.email("failed").increment();
            LOG.atError()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("email notification could not be published after retries");
        }
    }

    private static void header(ProducerRecord<String, String> rec, String key, String value) {
        rec.headers().add(key, value.getBytes(StandardCharsets.UTF_8));
    }
}
