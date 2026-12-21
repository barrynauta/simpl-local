package eu.simpl.contract.manager.service;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.NameBasedGenerator;
import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.config.Settings;
import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.LifecycleAction;
import eu.simpl.contract.manager.domain.Enums.RequestedBy;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.LifecycleRules;
import eu.simpl.contract.manager.domain.LifecycleRules.State;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.neighbour.Neighbours;
import eu.simpl.contract.manager.store.ContractStore;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Lifecycle actions after the agreement (D7, D22, D43, D44): counter-party first, then the local commit. */
@Service
public class LifecycleService {
    /** Fixed namespace of the name-based messageId (D43). */
    static final UUID NAMESPACE = UUID.fromString("6f1c2b0e-4d1a-5b8e-9a51-2f7c3d9e0a11");

    private static final NameBasedGenerator IDS = Generators.nameBasedGenerator(NAMESPACE);
    private static final Logger LOG = LoggerFactory.getLogger(LifecycleService.class);
    private final ContractStore store;
    private final Neighbours neighbours;
    private final Settings settings;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;

    public LifecycleService(
            ContractStore store,
            Neighbours neighbours,
            Settings settings,
            TransactionTemplate tx,
            ObjectMapper mapper) {
        this.store = store;
        this.neighbours = neighbours;
        this.settings = settings;
        this.tx = tx;
        this.mapper = mapper;
    }

    public static String messageId(String contractNegotiationId, LifecycleAction action, long version) {
        return IDS.generate(contractNegotiationId + "|" + action.name() + "|" + version)
                .toString();
    }

    /** POST /usageContracts/{id}/actions. */
    public Map<String, Object> act(String id, LifecycleAction action, String reason) {
        UsageContract c = store.find(id)
                .orElseThrow(() -> ApiException.notFound("No usage contract exists for this contractNegotiationId."));
        State to = allowed(c, action, false);
        ObjectNode msg = mapper.createObjectNode();
        msg.put("messageId", messageId(id, action, c.version));
        msg.put("action", action.name());
        if (reason != null) {
            msg.put("reason", reason);
        }
        msg.put("occurredAt", Times.format(Times.now()));
        msg.put("senderId", settings.participantId);
        neighbours.sendLifecycleMessage(id, mapper.writeValueAsString(msg));
        tx.executeWithoutResult(s -> {
            apply(c, to, action, reason, RequestedBy.SELF, Times.now());
            if (!store.update(c)) {
                throw ApiException.conflict("The usage contract was changed by another request. Try again.");
            }
        });
        return Views.usageContract(c, true, null);
    }

    /** Input of an inbound lifecycle message. */
    public record Message(
            String messageId, LifecycleAction action, String reason, Instant occurredAt, String senderId) {}

    /** POST /usageContracts/{id}/lifecycleMessages: the counter-party effect of D7. */
    public Map<String, Object> receive(String id, Message m) {
        UsageContract c = store.find(id)
                .orElseThrow(() -> ApiException.notFound("No usage contract exists for this contractNegotiationId."));
        String counterparty = c.side == Side.PROVIDER ? c.consumerId : c.providerId;
        if (counterparty == null
                || !counterparty.equals(m.senderId())
                || !LifecycleRules.mayTake(c.side.other(), m.action())) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", id)
                    .addKeyValue("action", m.action().name())
                    .log("security event: lifecycle message from a sender that may not send it");
            throw new ApiException(
                    eu.simpl.contract.common.web.ProblemType.FORBIDDEN,
                    eu.simpl.contract.common.web.Messages.FORBIDDEN);
        }
        if (store.messageSeen(m.messageId())) {
            return Views.usageContract(c, false, null);
        }
        State to = allowed(c, m.action(), true);
        UsageContract result = tx.execute(s -> {
            if (!store.rememberMessage(m.messageId(), id, Times.now())) {
                return store.find(id).orElseThrow();
            }
            apply(
                    c,
                    to,
                    m.action(),
                    m.reason(),
                    RequestedBy.COUNTERPARTY,
                    m.occurredAt() == null ? Times.now() : m.occurredAt());
            if (!store.update(c)) {
                throw ApiException.conflict("The usage contract was changed by another request. Try again.");
            }
            return c;
        });
        return Views.usageContract(result, false, null);
    }

    private static State allowed(UsageContract c, LifecycleAction action, boolean receiving) {
        if (c.establishmentStatus != EstablishmentStatus.FINALIZED) {
            throw ApiException.conflict("The usage contract is not agreed, so no lifecycle action is possible.");
        }
        State from = new State(c.lifecycleStatus, c.processStatus);
        var to = receiving ? LifecycleRules.receiving(from, action) : LifecycleRules.acting(c.side, from, action);
        return to.orElseThrow(
                () -> ApiException.conflict("The action " + action.name() + " is not allowed in the current state."));
    }

    private static void apply(
            UsageContract c, State to, LifecycleAction action, String reason, RequestedBy by, Instant when) {
        c.lifecycleStatus = to.lifecycle();
        c.processStatus = to.process();
        c.lastRequestAction = action;
        c.lastRequestReason = reason;
        c.lastRequestBy = by;
        c.lastRequestDate = when;
        c.lastUpdatedDate = Times.now();
    }
}
