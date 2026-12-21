package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFailure;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.common.Times;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.config.Neighbours;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.OfferStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import eu.simpl.contract.manager.store.SearchFilter;
import eu.simpl.contract.manager.store.TaskKind;
import eu.simpl.contract.manager.store.UsageContractRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The connector-facing establishment flows: existence check, create, offer receipt, status, verification trigger. */
@Service
public class EstablishmentService {

    public static final String UI_BACKEND_UNAVAILABLE = "Contract UI backend unavailable";
    private static final Logger LOG = LoggerFactory.getLogger(EstablishmentService.class);

    private final UsageContractRepository contracts;
    private final Notifications notifications;
    private final TransactionTemplate tx;
    private final Neighbours neighbours;
    private final ManagerProperties properties;
    private final JsonMapper mapper;
    private final Clock clock;

    public EstablishmentService(
            UsageContractRepository contracts,
            Notifications notifications,
            TransactionTemplate tx,
            Neighbours neighbours,
            ManagerProperties properties,
            JsonMapper mapper,
            Clock clock) {
        this.contracts = contracts;
        this.notifications = notifications;
        this.tx = tx;
        this.neighbours = neighbours;
        this.properties = properties;
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * The existence check (D11): registers the Provider side as INITIATED and tells whether an active usage contract
     * exists for the Consumer and resource.
     *
     * @param contractNegotiationId negotiation
     * @param filter consumerId, assetId and optional filters
     * @return the active usage contract found, if any
     */
    public Optional<UsageContract> existenceCheck(String contractNegotiationId, SearchFilter filter) {
        return tx.execute(status -> {
            Optional<UsageContract> active = contracts.findActive(filter, contractNegotiationId);
            Optional<UsageContract> existing = contracts.find(contractNegotiationId);
            if (existing.isEmpty()) {
                UsageContract record = newRecord(contractNegotiationId, Side.PROVIDER, EstablishmentStatus.INITIATED);
                record.consumerId = filter.consumerId();
                record.assetId = filter.assetId();
                record.providerId = filter.providerId();
                if (active.isPresent()) {
                    record.terminateEstablishment();
                }
                insert(record);
            } else if (active.isPresent() && existing.get().establishmentStatus == EstablishmentStatus.INITIATED) {
                UsageContract record = existing.get();
                record.terminateEstablishment();
                save(record);
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("activeContractFound", active.isPresent());
            active.ifPresent(a -> payload.put("contractAgreementId", a.contractAgreementId));
            notifications.connector(ConnectorNotification.EXISTENCE_CHECK_COMPLETED, contractNegotiationId, payload);
            return active;
        });
    }

    /**
     * Creates the usage contract offer on the Provider side (D12, D38).
     *
     * @param offer the create command
     * @return the record in CREATED
     */
    public UsageContract create(CreateCommand offer) {
        return tx.execute(status -> {
            if (contracts.agreementInUse(offer.contractAgreementId())) {
                throw ApiException.conflict("The contractAgreementId already belongs to a usage contract");
            }
            Optional<UsageContract> existing = contracts.find(offer.contractNegotiationId());
            if (existing.isPresent()
                    && (existing.get().side != Side.PROVIDER
                            || existing.get().establishmentStatus != EstablishmentStatus.INITIATED)) {
                throw ApiException.conflict("The usage contract is past the state where an offer can be created");
            }
            UsageContract record = existing.orElseGet(
                    () -> newRecord(offer.contractNegotiationId(), Side.PROVIDER, EstablishmentStatus.INITIATED));
            record.establishmentStatus = EstablishmentStatus.CREATED;
            record.lifecycleStatus = LifecycleStatus.PENDING;
            record.contractAgreementId = offer.contractAgreementId();
            record.contractDefinitionId = offer.contractDefinitionId();
            record.contractOfferId = offer.contractOfferId();
            record.assetId = offer.assetId();
            record.providerId = offer.providerId();
            record.consumerId = offer.consumerId();
            record.resourceName = offer.resourceName();
            record.providerName = offer.providerName();
            record.consumerName = offer.consumerName();
            record.humanReadable = offer.humanReadable();
            record.offerHash = offer.hash();
            if (existing.isPresent()) {
                save(record);
            } else {
                insert(record);
            }
            notifications.connector(
                    ConnectorNotification.OFFER_CREATED, record.contractNegotiationId, offerPayload(record));
            return record;
        });
    }

    private static Map<String, Object> offerPayload(UsageContract record) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("contractNegotiationId", record.contractNegotiationId);
        payload.put("contractAgreementId", record.contractAgreementId);
        payload.put("contractDefinitionId", record.contractDefinitionId);
        if (record.contractOfferId != null) {
            payload.put("contractOfferId", record.contractOfferId);
        }
        payload.put("assetId", record.assetId);
        payload.put("providerId", record.providerId);
        payload.put("consumerId", record.consumerId);
        payload.put("createdDate", Times.format(record.createdDate));
        payload.put("humanReadable", record.humanReadable);
        payload.put("hash", record.offerHash);
        return payload;
    }

    /**
     * Receives the usage contract offer on the Consumer side (D12): the UI backend first, then the record (D33).
     *
     * @param offer the received offer
     */
    public void receiveOffer(ReceivedOffer offer) {
        if (contracts.find(offer.contractNegotiationId()).isPresent()) {
            throw ApiException.conflict("An offer for this contractNegotiationId exists");
        }
        presentToUiBackend(offer);
        UsageContract record = newRecord(offer.contractNegotiationId(), Side.CONSUMER, EstablishmentStatus.CREATED);
        record.offerStatus = OfferStatus.CREATED;
        record.humanReadable = offer.humanReadable();
        record.offerHash = offer.hash();
        record.assetId = offer.assetId();
        record.providerId = offer.providerId();
        record.consumerId = offer.consumerId();
        record.contractAgreementId = offer.contractAgreementId();
        record.resourceName = offer.resourceName();
        record.providerName = offer.providerName();
        record.consumerName = offer.consumerName();
        insert(record);
    }

    private void presentToUiBackend(ReceivedOffer offer) {
        Map<String, String> body = Map.of("humanReadable", offer.humanReadable(), "hash", offer.hash());
        try {
            NeighbourResponse response = neighbours
                    .contractUi()
                    .call(
                            Neighbour.Mode.REQUEST,
                            HttpMethod.POST,
                            "/contractOffers/" + offer.contractNegotiationId(),
                            mapper.writeValueAsBytes(body),
                            Map.of("X-Api-Key", properties.uiApiKey()));
            if (response.status() == 409) {
                LOG.atInfo()
                        .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                        .log("The UI backend already holds this offer presentation; the record is created");
                return;
            }
            if (!response.ok()) {
                throw ApiException.internal(UI_BACKEND_UNAVAILABLE);
            }
        } catch (NeighbourFailure e) {
            LOG.atError()
                    .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                    .addKeyValue("failure", e.kind())
                    .log("The UI backend did not take the offer presentation; nothing is stored");
            throw ApiException.internal(UI_BACKEND_UNAVAILABLE);
        }
    }

    /**
     * PATCH .../status (D6, D40): TERMINATED ends an open establishment, FINALIZED applies the Consumer confirmation.
     *
     * @param contractAgreementId agreement
     * @param contractDefinitionId definition
     * @param target FINALIZED or TERMINATED
     * @return the record after the change
     */
    public UsageContract changeStatus(
            UUID contractAgreementId, String contractDefinitionId, EstablishmentStatus target) {
        return tx.execute(status -> {
            UsageContract record = byAgreement(contractAgreementId, contractDefinitionId);
            if (target == EstablishmentStatus.TERMINATED) {
                if (record.isFinal()) {
                    throw ApiException.conflict("The establishment has ended already");
                }
                record.terminateEstablishment();
                save(record);
                return record;
            }
            if (record.establishmentStatus == EstablishmentStatus.FINALIZED) {
                return record;
            }
            boolean confirmable = record.side == Side.PROVIDER
                    && record.establishmentStatus == EstablishmentStatus.FINALIZING
                    && record.providerSignatureDate != null;
            if (!confirmable) {
                throw ApiException.conflict("The usage contract cannot be finalised in its state");
            }
            record.finalizeEstablishment();
            save(record);
            return record;
        });
    }

    /**
     * Finds a record by agreement id and definition (404 when either differs).
     *
     * @param contractAgreementId agreement
     * @param contractDefinitionId definition, null to skip
     * @return the record
     */
    public UsageContract byAgreement(UUID contractAgreementId, String contractDefinitionId) {
        UsageContract record = contracts
                .findByAgreement(contractAgreementId)
                .orElseThrow(() -> ApiException.notFound("No usage contract for this contractAgreementId"));
        if (contractDefinitionId != null
                && record.contractDefinitionId != null
                && !record.contractDefinitionId.equals(contractDefinitionId)) {
            throw ApiException.notFound("No usage contract for this contractAgreementId and contractDefinitionId");
        }
        return record;
    }

    /**
     * PUT /verifications (D16): stores the received VC and starts the asynchronous validation.
     *
     * @param contractNegotiationId negotiation
     * @param credential the received VC
     */
    public void startVerification(String contractNegotiationId, JsonNode credential) {
        tx.executeWithoutResult(status -> {
            UsageContract record = contracts
                    .find(contractNegotiationId)
                    .orElseThrow(() -> ApiException.notFound("No usage contract for this contractNegotiationId"));
            if (!record.acceptsVerification()) {
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", contractNegotiationId)
                        .addKeyValue("reason", "DUPLICATE_OR_REPLAYED_SUBMISSION")
                        .addKeyValue("establishmentStatus", record.establishmentStatus)
                        .addKeyValue("validationResult", record.validationResult)
                        .log("Signed credential refused: duplicate or replayed submission");
                throw ApiException.conflict("A validation is running or finished, or the state does not allow one");
            }
            String text = mapper.writeValueAsString(credential);
            if (record.side == Side.PROVIDER) {
                record.consumerCredential = text;
                record.establishmentStatus = EstablishmentStatus.FINALIZING;
            } else {
                record.providerCredential = text;
            }
            record.validationResult = ValidationResult.PENDING;
            record.rejectionReason = null;
            record.validationDetail = null;
            record.validatedAt = null;
            save(record);
            notifications.task(TaskKind.VALIDATE, contractNegotiationId, 0);
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .addKeyValue("side", record.side)
                    .log("Validation started");
        });
    }

    UsageContract newRecord(String contractNegotiationId, Side side, EstablishmentStatus establishment) {
        UsageContract record = new UsageContract();
        Instant now = clock.instant();
        record.contractNegotiationId = contractNegotiationId;
        record.side = side;
        record.establishmentStatus = establishment;
        record.lifecycleStatus = LifecycleStatus.PENDING;
        record.processStatus = ProcessStatus.NONE;
        record.createdDate = now;
        record.lastUpdatedDate = now;
        return record;
    }

    private void insert(UsageContract record) {
        try {
            contracts.insert(record);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("The usage contract exists already");
        }
    }

    /**
     * Saves a change with the version check (409 when another change came first).
     *
     * @param record the changed record
     */
    void save(UsageContract record) {
        record.lastUpdatedDate = clock.instant();
        if (!contracts.update(record)) {
            throw ApiException.conflict("The usage contract was changed by another request");
        }
    }
}
