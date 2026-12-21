package eu.simpl.contract.manager.client;

import eu.simpl.contract.common.Correlation;
import eu.simpl.contract.common.NeighbourException;
import eu.simpl.contract.manager.config.CmProperties;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Connector notifications (D13): sent after the local change is committed, retried 3 times after 1 s, 2 s and 4 s,
 * then an ERROR line; a failed notification never undoes the local change.
 */
@Component
public class ConnectorNotifier {

    public static final List<String> TYPES = List.of(
            "EXISTENCE_CHECK_COMPLETED",
            "OFFER_CREATED",
            "USAGE_CONTRACT_OFFER_SIGNED",
            "USAGE_CONTRACT_SIGNED",
            "USAGE_CONTRACT_CONFIRMED",
            "VALIDATION_FAILED",
            "NEGOTIATION_TERMINATED");
    private static final Logger LOG = LoggerFactory.getLogger(ConnectorNotifier.class);

    private final Clients clients;
    private final ObjectMapper mapper;
    private final TaskExecutor executor;
    private final Clock clock;
    private final List<Duration> backoff;
    private final MeterRegistry meters;

    public ConnectorNotifier(
            Clients clients,
            ObjectMapper mapper,
            TaskExecutor applicationTaskExecutor,
            Clock clock,
            CmProperties props,
            MeterRegistry meters) {
        this.clients = clients;
        this.mapper = mapper;
        this.executor = applicationTaskExecutor;
        this.clock = clock;
        this.backoff = props.retryBackoff();
        this.meters = meters;
        for (String type : TYPES) {
            for (String outcome : List.of("sent", "failed")) {
                meters.counter("contract_connector_notifications", "type", type, "outcome", outcome);
            }
        }
    }

    /** Sends after the current transaction commits, or at once when none is active. */
    public void notifyAfterCommit(String negotiationId, String type, JsonNode payload) {
        ObjectNode message = mapper.createObjectNode()
                .put("type", type)
                .put("contractNegotiationId", negotiationId)
                .put("occurredAt", clock.instant().toString());
        message.set("payload", payload);
        Runnable send = () -> executor.execute(() -> deliver(negotiationId, type, message));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }

    void deliver(String negotiationId, String type, ObjectNode message) {
        var connector = clients.connector();
        byte[] body = mapper.writeValueAsBytes(message);
        for (int attempt = 0; attempt <= backoff.size(); attempt++) {
            try {
                connector.expectSuccess(
                        connector.post(connector.uri("/notifications/{id}", null, negotiationId), body));
                meters.counter("contract_connector_notifications", "type", type, "outcome", "sent")
                        .increment();
                return;
            } catch (NeighbourException e) {
                if (attempt == backoff.size()) {
                    break;
                }
                pause(backoff.get(attempt));
            }
        }
        meters.counter("contract_connector_notifications", "type", type, "outcome", "failed")
                .increment();
        LOG.atError()
                .addKeyValue("contractNegotiationId", negotiationId)
                .addKeyValue("notificationType", type)
                .addKeyValue(Correlation.MDC_KEY, MDC.get(Correlation.MDC_KEY))
                .log("Connector notification could not be delivered after retries");
    }

    static void pause(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
