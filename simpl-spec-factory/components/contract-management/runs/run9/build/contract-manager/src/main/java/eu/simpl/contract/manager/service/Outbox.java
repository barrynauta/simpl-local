package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.domain.TaskType;
import eu.simpl.contract.manager.store.TaskStore;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Puts follow-up work in the task outbox, inside the transaction of the change it follows, so it runs
 * only after the commit and never undoes it (D13, D33).
 */
@Component
public class Outbox {

    private final TaskStore tasks;
    private final Json json;
    private final Clock clock;

    public Outbox(TaskStore tasks, Json json, Clock clock) {
        this.tasks = tasks;
        this.json = json;
        this.clock = clock;
    }

    /** A connector notification of D13: {type, contractNegotiationId, occurredAt, payload}. */
    public void notifyConnector(String type, String contractNegotiationId, JsonNode payload) {
        Instant now = clock.instant();
        ObjectNode body = json.object();
        body.put("type", type);
        body.put("contractNegotiationId", contractNegotiationId);
        body.put("occurredAt", now.toString());
        body.set("payload", payload == null ? json.object() : payload);
        tasks.add(TaskType.NOTIFICATION, contractNegotiationId, json.write(body), now);
    }

    public void add(TaskType type, String contractNegotiationId) {
        tasks.add(type, contractNegotiationId, null, clock.instant());
    }
}
