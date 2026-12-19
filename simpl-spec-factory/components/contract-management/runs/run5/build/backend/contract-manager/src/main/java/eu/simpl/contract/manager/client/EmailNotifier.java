package eu.simpl.contract.manager.client;

import com.github.f4b6a3.uuid.UuidCreator;
import eu.simpl.contract.common.Correlation;
import eu.simpl.contract.manager.config.CmProperties;
import io.cloudevents.CloudEvent;
import io.cloudevents.core.builder.CloudEventBuilder;
import io.cloudevents.kafka.KafkaMessageFactory;
import java.net.URI;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * The email notification of D20: an EmailNotification as a CloudEvents 1.0.2 binary-mode Kafka message, handed to
 * the Notification Service. Failures are logged and never change the validation result.
 */
@Component
public class EmailNotifier {

    static final String SUBJECT = "Usage contract offer could not be validated";
    static final String TYPE = "eu.simpl.contract.notification.email.v1";
    private static final Logger LOG = LoggerFactory.getLogger(EmailNotifier.class);

    private final PartyClient parties;
    private final KafkaTemplate<String, byte[]> kafka;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final String topic;

    public EmailNotifier(
            PartyClient parties,
            KafkaTemplate<String, byte[]> kafka,
            ObjectMapper mapper,
            Clock clock,
            CmProperties props) {
        this.parties = parties;
        this.kafka = kafka;
        this.mapper = mapper;
        this.clock = clock;
        this.topic = props.notificationTopic();
    }

    public void validationRejected(String negotiationId, String consumerId, String rejectionReason) {
        Optional<String> email;
        try {
            email = parties.participantEmail(consumerId);
        } catch (RuntimeException e) {
            email = Optional.empty();
        }
        if (email.isEmpty()) {
            LOG.atError()
                    .addKeyValue("contractNegotiationId", negotiationId)
                    .log("Email notification not sent: the Consumer's email address could not be resolved");
            return;
        }
        publish(negotiationId, message(email.get(), negotiationId, rejectionReason));
    }

    Map<String, Object> message(String email, String negotiationId, String reason) {
        return Map.of(
                "channel",
                "EMAIL",
                "to",
                List.of(email),
                "cc",
                List.of(),
                "subject",
                SUBJECT,
                "message",
                "The signed usage contract offer for contract negotiation " + negotiationId
                        + " could not be validated by the Provider. Reason: " + reason
                        + ". The contract establishment cannot continue with this signed offer.");
    }

    void publish(String negotiationId, Map<String, Object> data) {
        CloudEvent event = CloudEventBuilder.v1()
                .withId(UuidCreator.getTimeOrderedEpoch().toString())
                .withSource(URI.create("contract-manager"))
                .withType(TYPE)
                .withTime(clock.instant().atOffset(ZoneOffset.UTC))
                .withDataContentType("application/json")
                .withExtension("correlationid", Correlation.current())
                .withData(mapper.writeValueAsBytes(data))
                .build();
        ProducerRecord<Void, byte[]> binary =
                KafkaMessageFactory.createWriter(topic).writeBinary(event);
        ProducerRecord<String, byte[]> record =
                new ProducerRecord<>(topic, null, negotiationId, binary.value(), binary.headers());
        String correlationId = Correlation.current();
        kafka.send(record).whenComplete((result, error) -> {
            if (error == null) {
                LOG.atInfo()
                        .addKeyValue(Correlation.MDC_KEY, correlationId)
                        .addKeyValue("contractNegotiationId", negotiationId)
                        .log("Email notification handed over to the Notification Service");
            } else {
                LOG.atError()
                        .addKeyValue(Correlation.MDC_KEY, correlationId)
                        .addKeyValue("contractNegotiationId", negotiationId)
                        .setCause(error)
                        .log("Email notification could not be published");
            }
        });
    }
}
