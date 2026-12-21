package eu.simpl.contract.manager.service;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.NameBasedGenerator;
import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.config.ManagerSettings;
import eu.simpl.contract.manager.domain.LifecycleAction;
import eu.simpl.contract.manager.domain.LifecycleRules;
import eu.simpl.contract.manager.domain.LifecycleState;
import eu.simpl.contract.manager.domain.RequestedBy;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.MessageStore;
import eu.simpl.contract.manager.store.UsageContractStore;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.node.ObjectNode;

/**
 * Lifecycle actions after the agreement (D7, D22, D43, D44, D65): the counter-party first, then the
 * local commit; inbound messages applied once per messageId.
 */
@Service
public class LifecycleService {

    /** Fixed namespace of the name-based messageId of D43. */
    static final UUID MESSAGE_NAMESPACE = UUID.fromString("6f1c2a3e-6d0b-5b7e-9a51-3c2f8f0e4d21");

    private static final Logger LOG = LoggerFactory.getLogger(LifecycleService.class);
    private static final NameBasedGenerator MESSAGE_IDS = Generators.nameBasedGenerator(MESSAGE_NAMESPACE);

    private final UsageContractStore store;
    private final MessageStore messages;
    private final Neighbours neighbours;
    private final Json json;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final ManagerSettings settings;

    public LifecycleService(
            UsageContractStore store,
            MessageStore messages,
            Neighbours neighbours,
            Json json,
            Clock clock,
            TransactionTemplate tx,
            ManagerSettings settings) {
        this.store = store;
        this.messages = messages;
        this.neighbours = neighbours;
        this.json = json;
        this.clock = clock;
        this.tx = tx;
        this.settings = settings;
    }

    /** UUID v5 over contractNegotiationId, action and record version (D43). */
    static UUID messageId(String contractNegotiationId, LifecycleAction action, long version) {
        return MESSAGE_IDS.generate(contractNegotiationId + "|" + action.name() + "|" + version);
    }

    /** A user's action: 404, 409, 500 when the counter-party does not confirm; else the updated record. */
    public UsageContract act(String contractNegotiationId, LifecycleAction action, String reason) {
        UsageContract record = store.find(contractNegotiationId)
                .orElseThrow(() -> ApiException.notFound(EstablishmentService.NOT_FOUND));
        LifecycleState next = LifecycleRules.act(
                        record.side, action, new LifecycleState(record.lifecycleStatus, record.processStatus))
                .orElseThrow(() -> ApiException.conflict("The action " + action + " is not allowed in this state"));
        Instant now = clock.instant();
        sendToCounterparty(record, action, reason, now);
        return tx.execute(status -> {
            UsageContract current = store.find(contractNegotiationId).orElseThrow();
            if (current.version != record.version) {
                throw ApiException.conflict("The usage contract changed meanwhile; repeat the action");
            }
            apply(current, next, action, reason, RequestedBy.SELF, now);
            store.update(current);
            return current;
        });
    }

    private void sendToCounterparty(UsageContract record, LifecycleAction action, String reason, Instant now) {
        ObjectNode message = json.object();
        message.put(
                "messageId",
                messageId(record.contractNegotiationId, action, record.version).toString());
        message.put("action", action.name());
        if (reason != null) {
            message.put("reason", reason);
        }
        message.put("occurredAt", now.toString());
        message.put("senderId", settings.participantId());
        NeighbourResponse response;
        try {
            response = neighbours
                    .counterparty()
                    .call(
                            CallKind.REQUEST,
                            HttpMethod.POST,
                            "/usageContracts/{id}/lifecycleMessages",
                            json.write(message),
                            record.contractNegotiationId);
        } catch (NeighbourException e) {
            throw ApiException.serverError(Details.COUNTERPARTY);
        }
        if (!response.is2xx()) {
            throw ApiException.serverError(Details.COUNTERPARTY);
        }
    }

    /** Inbound message of the counter-party (D22, D44): 404, 403, repeat = no change, 409, else applied. */
    public UsageContract receive(
            String contractNegotiationId, UUID messageId, LifecycleAction action, String reason, String senderId) {
        return tx.execute(status -> {
            UsageContract record = store.find(contractNegotiationId)
                    .orElseThrow(() -> ApiException.notFound(EstablishmentService.NOT_FOUND));
            String counterparty = record.side == Side.CONSUMER ? record.providerId : record.consumerId;
            Side senderSide = LifecycleRules.other(record.side);
            if (counterparty == null || !counterparty.equals(senderId) || !LifecycleRules.mayTake(senderSide, action)) {
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", contractNegotiationId)
                        .addKeyValue("action", action.name())
                        .log("security event: lifecycle message from a sender that may not send it");
                throw ApiException.forbidden();
            }
            if (messages.seen(messageId)) {
                return record;
            }
            LifecycleState next = LifecycleRules.receive(
                            record.side, action, new LifecycleState(record.lifecycleStatus, record.processStatus))
                    .orElseThrow(() -> ApiException.conflict("The action " + action + " is not allowed in this state"));
            Instant now = clock.instant();
            messages.record(messageId, contractNegotiationId, now);
            apply(record, next, action, reason, RequestedBy.COUNTERPARTY, now);
            store.update(record);
            return record;
        });
    }

    private static void apply(
            UsageContract record,
            LifecycleState next,
            LifecycleAction action,
            String reason,
            RequestedBy by,
            Instant now) {
        record.lifecycleStatus = next.lifecycle();
        record.processStatus = next.process();
        record.recordRequest(action, reason, by, now);
        record.lastUpdatedDate = now;
    }
}
