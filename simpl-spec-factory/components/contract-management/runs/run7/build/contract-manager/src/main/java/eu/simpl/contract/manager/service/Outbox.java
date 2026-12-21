package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.Correlation;
import eu.simpl.contract.manager.domain.Enums.NotificationType;
import eu.simpl.contract.manager.store.TaskStore;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Records work to do after the commit, in the same transaction as the change (D13, D33). */
@Component
public class Outbox {
    public static final String NOTIFY = "NOTIFY";
    public static final String VALIDATE = "VALIDATE";
    public static final String SIGN = "SIGN";
    public static final String EMAIL = "EMAIL";
    /** One try plus three retries after 1 s, 2 s and 4 s (D32, D41). */
    public static final int RETRIED = 4;

    private final TaskStore tasks;
    private final ObjectMapper mapper;

    public Outbox(TaskStore tasks, ObjectMapper mapper) {
        this.tasks = tasks;
        this.mapper = mapper;
    }

    /** A connector notification {type, contractNegotiationId, occurredAt, payload}. */
    public void notifyConnector(NotificationType type, String contractNegotiationId, Map<String, Object> payload) {
        ObjectNode n = mapper.createObjectNode();
        n.put("type", type.name());
        n.put("contractNegotiationId", contractNegotiationId);
        n.put("occurredAt", Times.format(Times.now()));
        n.set("payload", mapper.valueToTree(payload));
        tasks.enqueue(
                NOTIFY,
                contractNegotiationId,
                mapper.writeValueAsString(n),
                Correlation.current(),
                RETRIED,
                Times.now());
    }

    public void validate(String contractNegotiationId) {
        tasks.enqueue(VALIDATE, contractNegotiationId, null, Correlation.current(), 1, Times.now());
    }

    public void sign(String contractNegotiationId) {
        tasks.enqueue(SIGN, contractNegotiationId, null, Correlation.current(), RETRIED, Times.now());
    }

    public void email(String contractNegotiationId, String rejectionReason) {
        tasks.enqueue(EMAIL, contractNegotiationId, rejectionReason, Correlation.current(), 1, Times.now());
    }
}
