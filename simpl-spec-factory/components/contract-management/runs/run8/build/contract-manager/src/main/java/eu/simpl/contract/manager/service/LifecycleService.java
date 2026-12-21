package eu.simpl.contract.manager.service;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.NameBasedGenerator;
import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFailure;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.common.Times;
import eu.simpl.contract.manager.config.CounterpartyKey;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.config.Neighbours;
import eu.simpl.contract.manager.domain.LifecycleAction;
import eu.simpl.contract.manager.domain.LifecycleRules;
import eu.simpl.contract.manager.domain.LifecycleState;
import eu.simpl.contract.manager.domain.RequestedBy;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.LifecycleMessageRepository;
import eu.simpl.contract.manager.store.UsageContractRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Lifecycle actions after the agreement (D7, D22, D43, D44, D65): counter-party first, then the local commit. */
@Service
public class LifecycleService {

    public static final String COUNTERPARTY_UNAVAILABLE = "Counter-party unavailable";
    /** Fixed namespace of the name-based message ids (D43). */
    static final UUID MESSAGE_NAMESPACE = UUID.fromString("6f1c4b0e-4f0a-5b7e-9c55-2d1f0c8e7a31");

    private static final Logger LOG = LoggerFactory.getLogger(LifecycleService.class);

    private final UsageContractRepository contracts;
    private final LifecycleMessageRepository messages;
    private final EstablishmentService establishment;
    private final Neighbours neighbours;
    private final CounterpartyKey counterpartyKey;
    private final ManagerProperties properties;
    private final TransactionTemplate tx;
    private final JsonMapper mapper;
    private final Clock clock;
    private final NameBasedGenerator messageIds = Generators.nameBasedGenerator(MESSAGE_NAMESPACE);

    public LifecycleService(
            UsageContractRepository contracts,
            LifecycleMessageRepository messages,
            EstablishmentService establishment,
            Neighbours neighbours,
            CounterpartyKey counterpartyKey,
            ManagerProperties properties,
            TransactionTemplate tx,
            JsonMapper mapper,
            Clock clock) {
        this.contracts = contracts;
        this.messages = messages;
        this.establishment = establishment;
        this.neighbours = neighbours;
        this.counterpartyKey = counterpartyKey;
        this.properties = properties;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * A user's lifecycle action (D22).
     *
     * @param contractNegotiationId usage contract
     * @param action action
     * @param reason reason, already validated
     * @return the updated record
     */
    public UsageContract act(String contractNegotiationId, LifecycleAction action, String reason) {
        UsageContract record = find(contractNegotiationId);
        LifecycleState next = LifecycleRules.onActingSide(record.side, state(record), action)
                .orElseThrow(
                        () -> ApiException.conflict("The action is not allowed in the state of the usage contract"));
        UUID messageId = messageId(record, action);
        sendToCounterparty(record, action, reason, messageId);
        return tx.execute(status -> {
            apply(record, next, action, reason, RequestedBy.SELF);
            establishment.save(record);
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .addKeyValue("action", action)
                    .addKeyValue("messageId", messageId)
                    .log("Lifecycle action applied");
            return record;
        });
    }

    /**
     * An inbound lifecycle message from the counter-party (D22, D44).
     *
     * @param contractNegotiationId usage contract
     * @param message the message
     * @return the record after the message
     */
    public UsageContract receive(String contractNegotiationId, LifecycleMessage message) {
        return tx.execute(status -> {
            UsageContract record = find(contractNegotiationId);
            String counterparty = record.side == Side.CONSUMER ? record.providerId : record.consumerId;
            Side senderSide = record.side == Side.CONSUMER ? Side.PROVIDER : Side.CONSUMER;
            if (!message.senderId().equals(counterparty)
                    || !LifecycleRules.partyMayTake(senderSide, message.action())) {
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", contractNegotiationId)
                        .addKeyValue("action", message.action())
                        .log("Security event: lifecycle message from a sender that is not the counter-party, refused");
                throw ApiException.forbidden("The sender may not take this action on this usage contract");
            }
            if (messages.seen(message.messageId())) {
                return record;
            }
            LifecycleState next = LifecycleRules.onCounterpartySide(record.side, state(record), message.action())
                    .orElseThrow(() ->
                            ApiException.conflict("The message is not allowed in the state of the usage contract"));
            apply(record, next, message.action(), message.reason(), RequestedBy.COUNTERPARTY);
            establishment.save(record);
            messages.record(message.messageId(), contractNegotiationId);
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .addKeyValue("action", message.action())
                    .log("Lifecycle message from the counter-party applied");
            return record;
        });
    }

    UUID messageId(UsageContract record, LifecycleAction action) {
        return messageIds.generate(record.contractNegotiationId + "|" + action.name() + "|" + record.version);
    }

    private void sendToCounterparty(UsageContract record, LifecycleAction action, String reason, UUID messageId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", messageId.toString());
        body.put("action", action.name());
        if (reason != null) {
            body.put("reason", reason);
        }
        body.put("occurredAt", Times.format(clock.instant()));
        body.put("senderId", properties.participantId());
        try {
            NeighbourResponse response = neighbours
                    .counterparty()
                    .call(
                            Neighbour.Mode.REQUEST,
                            HttpMethod.POST,
                            "/usageContracts/" + record.contractNegotiationId + "/lifecycleMessages",
                            mapper.writeValueAsBytes(body),
                            Map.of("X-Api-Key", counterpartyKey.value()));
            if (!response.ok()) {
                LOG.atError()
                        .addKeyValue("contractNegotiationId", record.contractNegotiationId)
                        .addKeyValue("counterpartyStatus", response.status())
                        .log("The counter-party did not confirm the lifecycle action; nothing changes");
                throw ApiException.internal(COUNTERPARTY_UNAVAILABLE);
            }
        } catch (NeighbourFailure e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("contractNegotiationId", record.contractNegotiationId)
                    .log("The counter-party did not confirm the lifecycle action; nothing changes");
            throw ApiException.internal(COUNTERPARTY_UNAVAILABLE);
        }
    }

    private void apply(
            UsageContract record, LifecycleState next, LifecycleAction action, String reason, RequestedBy by) {
        Instant now = clock.instant();
        record.lifecycleStatus = next.lifecycle();
        record.processStatus = next.process();
        record.recordRequest(action, reason, by, now);
    }

    private UsageContract find(String contractNegotiationId) {
        return contracts
                .find(contractNegotiationId)
                .orElseThrow(() -> ApiException.notFound("No usage contract for this contractNegotiationId"));
    }

    private static LifecycleState state(UsageContract record) {
        return new LifecycleState(record.lifecycleStatus, record.processStatus);
    }
}
