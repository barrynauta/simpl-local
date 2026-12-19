package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.CorrelationIdFilter;
import eu.simpl.contract.common.Times;
import eu.simpl.contract.manager.store.TaskKind;
import eu.simpl.contract.manager.store.TaskRepository;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Puts connector notifications and emails in the outbox, inside the transaction of the change they report, so they
 * go out only after the commit and never undo it (D13, D33).
 */
@Component
public class Notifications {

    private final TaskRepository tasks;
    private final JsonMapper mapper;
    private final Clock clock;
    private final TraceContexts traces;

    public Notifications(TaskRepository tasks, JsonMapper mapper, Clock clock, TraceContexts traces) {
        this.tasks = tasks;
        this.mapper = mapper;
        this.clock = clock;
        this.traces = traces;
    }

    /**
     * Queues a connector notification {type, contractNegotiationId, occurredAt, payload}.
     *
     * @param type notification type
     * @param contractNegotiationId usage contract
     * @param payload type-specific payload
     */
    public void connector(ConnectorNotification type, String contractNegotiationId, Map<String, ?> payload) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("type", type.name());
        message.put("contractNegotiationId", contractNegotiationId);
        message.put("occurredAt", Times.format(clock.instant()));
        message.put("payload", payload);
        tasks.enqueue(
                TaskKind.NOTIFY,
                contractNegotiationId,
                mapper.writeValueAsString(message),
                correlationId(),
                traces.current(),
                clock.instant());
    }

    /**
     * Queues the email of D20 for a REJECTED Provider-side validation.
     *
     * @param contractNegotiationId usage contract
     * @param reason rejection reason
     */
    public void email(String contractNegotiationId, String reason) {
        tasks.enqueue(
                TaskKind.EMAIL, contractNegotiationId, reason, correlationId(), traces.current(), clock.instant());
    }

    /**
     * Queues work without payload (validation, signing retry).
     *
     * @param kind kind
     * @param contractNegotiationId usage contract
     * @param delaySeconds delay before the first try
     */
    public void task(TaskKind kind, String contractNegotiationId, long delaySeconds) {
        tasks.enqueue(
                kind,
                contractNegotiationId,
                null,
                correlationId(),
                traces.current(),
                clock.instant().plusSeconds(delaySeconds));
    }

    static String correlationId() {
        return MDC.get(CorrelationIdFilter.MDC_KEY);
    }
}
