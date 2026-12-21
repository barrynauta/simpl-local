package eu.simpl.contract.manager.service;

import com.fasterxml.uuid.Generators;
import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import eu.simpl.contract.manager.config.ManagerSettings;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.UsageContractStore;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The email notification of D20 after a REJECTED Provider-side validation: recipient from the
 * participant directory, EmailNotification on Kafka in CloudEvents 1.0.2 binary mode (API-65 to API-74).
 * The email address is never logged.
 */
@Service
public class EmailNotifier {

    static final String CE_TYPE = "eu.simpl.contract.notification.email.v1";
    static final String SUBJECT = "Usage contract offer could not be validated";
    private static final Logger LOG = LoggerFactory.getLogger(EmailNotifier.class);

    private final UsageContractStore store;
    private final Neighbours neighbours;
    private final KafkaTemplate<String, String> kafka;
    private final Json json;
    private final Clock clock;
    private final ManagerSettings settings;
    private final ManagerMetrics metrics;

    public EmailNotifier(
            UsageContractStore store,
            Neighbours neighbours,
            KafkaTemplate<String, String> kafka,
            Json json,
            Clock clock,
            ManagerSettings settings,
            ManagerMetrics metrics) {
        this.store = store;
        this.neighbours = neighbours;
        this.kafka = kafka;
        this.json = json;
        this.clock = clock;
        this.settings = settings;
        this.metrics = metrics;
    }

    public void send(String contractNegotiationId) {
        UsageContract record = store.find(contractNegotiationId).orElse(null);
        if (record == null || record.consumerId == null) {
            return;
        }
        String email = lookupEmail(record.consumerId);
        if (email == null) {
            metrics.email("no_recipient");
            LOG.atError()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("email notification not sent: the Consumer's email address could not be resolved");
            return;
        }
        ProducerRecord<String, String> message = message(record, email);
        kafka.send(message).whenComplete((result, error) -> {
            if (error == null) {
                metrics.email("published");
                LOG.atInfo()
                        .addKeyValue("contractNegotiationId", contractNegotiationId)
                        .addKeyValue("ceId", header(message, "ce_id"))
                        .log("email notification handed over to the Notification Service topic");
            } else {
                metrics.email("failed");
                LOG.atError()
                        .addKeyValue("contractNegotiationId", contractNegotiationId)
                        .setCause(error)
                        .log("email notification could not be published");
            }
        });
    }

    String lookupEmail(String consumerId) {
        try {
            NeighbourResponse response = neighbours
                    .participants()
                    .call(CallKind.BACKGROUND, HttpMethod.GET, "/participants/{id}", null, consumerId);
            JsonNode body = response.is2xx() ? json.read(response.body()) : null;
            return CredentialChecks.text(body, "email");
        } catch (NeighbourException e) {
            return null;
        }
    }

    ProducerRecord<String, String> message(UsageContract record, String email) {
        ObjectNode data = json.object();
        data.put("channel", "EMAIL");
        data.putArray("to").add(email);
        data.putArray("cc");
        data.put("subject", SUBJECT);
        data.put(
                "message",
                "The signed usage contract offer for contract negotiation " + record.contractNegotiationId
                        + " could not be validated by the Provider. Reason: " + record.rejectionReason
                        + ". The contract establishment cannot continue with this signed offer.");
        ProducerRecord<String, String> message =
                new ProducerRecord<>(settings.notificationTopic(), record.contractNegotiationId, json.write(data));
        add(message, "ce_id", Generators.timeBasedEpochGenerator().generate().toString());
        add(message, "ce_source", "contract-manager");
        add(message, "ce_type", CE_TYPE);
        add(message, "ce_specversion", "1.0");
        add(message, "ce_time", (record.validatedAt != null ? record.validatedAt : clock.instant()).toString());
        add(message, "content-type", "application/json");
        String correlationId = MDC.get("correlationId");
        if (correlationId != null) {
            add(message, "ce_correlationid", correlationId);
        }
        return message;
    }

    private static void add(ProducerRecord<String, String> message, String name, String value) {
        message.headers().add(name, value.getBytes(StandardCharsets.UTF_8));
    }

    private static String header(ProducerRecord<String, String> message, String name) {
        var header = message.headers().lastHeader(name);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
