package eu.simpl.contract.manager.service;

import com.github.f4b6a3.uuid.UuidCreator;
import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.manager.client.PartyClient;
import eu.simpl.contract.manager.config.CmProperties;
import eu.simpl.contract.manager.domain.LifecycleAction;
import eu.simpl.contract.manager.domain.LifecycleRules;
import eu.simpl.contract.manager.domain.RequestedBy;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.persistence.LifecycleMessageRepository;
import eu.simpl.contract.manager.persistence.UsageContractRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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

    /** Fixed namespace of the name-based message ids (D43). */
    static final UUID MESSAGE_NAMESPACE = UUID.fromString("6f0d2a8e-3c1b-5f7a-9e44-2b7c1d5a9f10");

    private static final Logger LOG = LoggerFactory.getLogger(LifecycleService.class);

    private final UsageContractRepository repository;
    private final LifecycleMessageRepository messages;
    private final PartyClient parties;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final String participantId;
    private final MeterRegistry meters;

    public LifecycleService(
            UsageContractRepository repository,
            LifecycleMessageRepository messages,
            PartyClient parties,
            TransactionTemplate tx,
            ObjectMapper mapper,
            Clock clock,
            CmProperties props,
            MeterRegistry meters) {
        this.repository = repository;
        this.messages = messages;
        this.parties = parties;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
        this.participantId = props.participantId();
        this.meters = meters;
        for (LifecycleAction action : LifecycleAction.values()) {
            meters.counter("contract_lifecycle_actions", "action", action.name(), "requestedBy", "SELF");
            meters.counter("contract_lifecycle_actions", "action", action.name(), "requestedBy", "COUNTERPARTY");
        }
    }

    Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    /** POST /usageContracts/{id}/actions by a user of this side. */
    public UsageContract act(String negotiationId, LifecycleAction action, String reason) {
        UsageContract record =
                repository.find(negotiationId).orElseThrow(() -> ApiException.notFound("Usage contract"));
        LifecycleRules.State next = record.ownAction(action)
                .orElseThrow(() -> ApiException.conflict("The action is not allowed in the current state"));
        UUID messageId = messageId(negotiationId, action, record.getVersion());
        ObjectNode message = mapper.createObjectNode()
                .put("messageId", messageId.toString())
                .put("action", action.name())
                .put("occurredAt", now().toString())
                .put("senderId", participantId);
        if (reason != null) {
            message.put("reason", reason);
        }
        parties.sendLifecycleMessage(negotiationId, message);
        record.applyLifecycle(next, action, reason, RequestedBy.SELF, now());
        if (!repository.update(record)) {
            throw ApiException.conflict("The usage contract changed at the same time");
        }
        meters.counter("contract_lifecycle_actions", "action", action.name(), "requestedBy", "SELF")
                .increment();
        return record;
    }

    /** The name-based UUID v5 of D43: a repeat of the same action on the same version sends the same id. */
    static UUID messageId(String negotiationId, LifecycleAction action, long version) {
        return UuidCreator.getNameBasedSha1(MESSAGE_NAMESPACE, negotiationId + "|" + action.name() + "|" + version);
    }

    /** POST /usageContracts/{id}/lifecycleMessages from the counter-party (D22, D44). */
    public UsageContract receive(String negotiationId, Requests.LifecycleMessage message) {
        return tx.execute(status -> {
            UsageContract record =
                    repository.find(negotiationId).orElseThrow(() -> ApiException.notFound("Usage contract"));
            Side sender = record.isProvider() ? Side.CONSUMER : Side.PROVIDER;
            if (!message.senderId().equals(record.counterpartyId())
                    || !LifecycleRules.actorMay(sender, message.action())) {
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", negotiationId)
                        .log("Security event: lifecycle message from a sender that may not send it");
                throw ApiException.forbidden();
            }
            if (messages.seen(message.messageId())) {
                return record;
            }
            LifecycleRules.State next = record.counterpartyAction(message.action())
                    .orElseThrow(() -> ApiException.conflict("The action is not allowed in the current state"));
            messages.record(message.messageId(), negotiationId, now());
            record.applyLifecycle(next, message.action(), message.reason(), RequestedBy.COUNTERPARTY, now());
            if (!repository.update(record)) {
                throw ApiException.conflict("The usage contract changed at the same time");
            }
            meters.counter(
                            "contract_lifecycle_actions",
                            "action",
                            message.action().name(),
                            "requestedBy",
                            "COUNTERPARTY")
                    .increment();
            return record;
        });
    }
}
