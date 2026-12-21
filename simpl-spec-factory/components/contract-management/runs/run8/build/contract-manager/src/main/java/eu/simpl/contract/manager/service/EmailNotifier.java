package eu.simpl.contract.manager.service;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFailure;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.config.Neighbours;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.UsageContractRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The email notification after a REJECTED Provider-side validation (D20, D51): recipient from the participant
 * directory, EmailNotification published to Kafka as a CloudEvent in binary mode (API-65 to API-74).
 */
@Component
public class EmailNotifier {

    public static final String SUBJECT = "Usage contract offer could not be validated";
    public static final String CE_TYPE = "eu.simpl.contract.notification.email.v1";
    public static final String CE_SOURCE = "contract-manager";
    private static final Logger LOG = LoggerFactory.getLogger(EmailNotifier.class);

    private final UsageContractRepository contracts;
    private final Neighbours neighbours;
    private final KafkaTemplate<String, String> kafka;
    private final ManagerProperties properties;
    private final JsonMapper mapper;
    private final Clock clock;
    private final MeterRegistry meters;
    private final TimeBasedEpochGenerator eventIds = Generators.timeBasedEpochGenerator();

    public EmailNotifier(
            UsageContractRepository contracts,
            Neighbours neighbours,
            KafkaTemplate<String, String> kafka,
            ManagerProperties properties,
            JsonMapper mapper,
            Clock clock,
            MeterRegistry meters) {
        this.contracts = contracts;
        this.neighbours = neighbours;
        this.kafka = kafka;
        this.properties = properties;
        this.mapper = mapper;
        this.clock = clock;
        this.meters = meters;
        for (String outcome : List.of("published", "failed", "no_recipient")) {
            meters.counter("contract_email_notifications", "outcome", outcome);
        }
    }

    /**
     * Resolves the recipient and publishes the notification; failures are logged, never retried here (D20).
     *
     * @param contractNegotiationId usage contract
     * @param rejectionReason reason of the REJECTED result
     * @param correlationId correlation id of the flow
     */
    public void send(String contractNegotiationId, String rejectionReason, String correlationId) {
        UsageContract record = contracts.find(contractNegotiationId).orElse(null);
        if (record == null) {
            return;
        }
        Optional<String> email = recipient(record.consumerId);
        if (email.isEmpty()) {
            meters.counter("contract_email_notifications", "outcome", "no_recipient")
                    .increment();
            LOG.atError()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Email notification not sent: the Consumer's email address cannot be resolved");
            return;
        }
        publish(contractNegotiationId, message(contractNegotiationId, rejectionReason, email.get()), correlationId);
    }

    private Optional<String> recipient(String consumerId) {
        if (consumerId == null) {
            return Optional.empty();
        }
        try {
            NeighbourResponse response = neighbours
                    .participants()
                    .call(
                            Neighbour.Mode.REQUEST,
                            HttpMethod.GET,
                            "/participants/" + URLEncoder.encode(consumerId, StandardCharsets.UTF_8),
                            null,
                            Map.of());
            if (!response.ok()) {
                return Optional.empty();
            }
            JsonNode node = mapper.readTree(response.body());
            return CredentialChecks.textOf(node, "email");
        } catch (NeighbourFailure | tools.jackson.core.JacksonException e) {
            return Optional.empty();
        }
    }

    static Map<String, Object> message(String contractNegotiationId, String rejectionReason, String email) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("channel", "EMAIL");
        data.put("to", List.of(email));
        data.put("cc", List.of());
        data.put("subject", SUBJECT);
        data.put(
                "message",
                "The signed usage contract offer for contract negotiation " + contractNegotiationId
                        + " could not be validated by the Provider. Reason: " + rejectionReason
                        + ". The contract establishment cannot continue with this signed offer.");
        return data;
    }

    private void publish(String contractNegotiationId, Map<String, Object> data, String correlationId) {
        ProducerRecord<String, String> record = new ProducerRecord<>(
                properties.notificationTopic(), contractNegotiationId, mapper.writeValueAsString(data));
        header(record, "ce_id", eventIds.generate().toString());
        header(record, "ce_source", CE_SOURCE);
        header(record, "ce_type", CE_TYPE);
        header(record, "ce_specversion", "1.0");
        header(record, "ce_time", DateTimeFormatter.ISO_INSTANT.format(clock.instant()));
        header(record, "content-type", "application/json");
        header(record, "ce_datacontenttype", "application/json");
        if (correlationId != null) {
            header(record, "ce_correlationid", correlationId);
        }
        try {
            kafka.send(record).get(35, TimeUnit.SECONDS);
            meters.counter("contract_email_notifications", "outcome", "published")
                    .increment();
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Email notification handed over to the Notification Service (broker acknowledged)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            failed(contractNegotiationId, e);
        } catch (Exception e) {
            failed(contractNegotiationId, e);
        }
    }

    private void failed(String contractNegotiationId, Exception e) {
        meters.counter("contract_email_notifications", "outcome", "failed").increment();
        LOG.atError()
                .setCause(e)
                .addKeyValue("contractNegotiationId", contractNegotiationId)
                .log("Email notification could not be published; the validation result is unchanged");
    }

    private static void header(ProducerRecord<String, String> record, String name, String value) {
        record.headers().add(new RecordHeader(name, value.getBytes(StandardCharsets.UTF_8)));
    }
}
