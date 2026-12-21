package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.config.Settings;
import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.NotificationType;
import eu.simpl.contract.manager.domain.Enums.OfferStatus;
import eu.simpl.contract.manager.domain.Enums.ProcessStatus;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.Enums.ValidationResult;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.neighbour.Neighbours;
import eu.simpl.contract.manager.store.ContractStore;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** The establishment flows of BP07: existence check, create, offer receipt, offer decision, verification, status. */
@Service
public class EstablishmentService {
    private static final Logger LOG = LoggerFactory.getLogger(EstablishmentService.class);
    private final ContractStore store;
    private final Outbox outbox;
    private final Neighbours neighbours;
    private final Settings settings;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;

    public EstablishmentService(
            ContractStore store,
            Outbox outbox,
            Neighbours neighbours,
            Settings settings,
            TransactionTemplate tx,
            ObjectMapper mapper) {
        this.store = store;
        this.outbox = outbox;
        this.neighbours = neighbours;
        this.settings = settings;
        this.tx = tx;
        this.mapper = mapper;
    }

    /** Input of the existence check (D11). */
    public record SearchInput(String consumerId, String assetId, Map<String, String> extraFilters) {}

    /** D11: registers the Provider side as INITIATED and answers whether an active usage contract exists. */
    public Map<String, Object> existenceCheck(String id, SearchInput in) {
        Optional<UsageContract> active = conflictOnDuplicate(() -> tx.execute(s -> {
            Optional<UsageContract> found = store.findActive(in.consumerId(), in.assetId(), id, in.extraFilters());
            Instant now = Times.now();
            UsageContract c = store.find(id).orElse(null);
            if (c == null) {
                c = new UsageContract();
                c.contractNegotiationId = id;
                c.side = Side.PROVIDER;
                c.consumerId = in.consumerId();
                c.assetId = in.assetId();
                c.providerId = in.extraFilters().get("providerId");
                c.establishment(EstablishmentStatus.INITIATED);
                c.createdDate = now;
                c.lastUpdatedDate = now;
                store.insert(c);
            }
            if (found.isPresent()
                    && c.side == Side.PROVIDER
                    && c.establishmentStatus == EstablishmentStatus.INITIATED) {
                c.establishment(EstablishmentStatus.TERMINATED);
                c.lastUpdatedDate = now;
                save(c);
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("activeContractFound", found.isPresent());
            found.ifPresent(a -> Views.put(payload, "contractAgreementId", a.contractAgreementId));
            outbox.notifyConnector(NotificationType.EXISTENCE_CHECK_COMPLETED, id, payload);
            return found;
        }));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("activeContractFound", active.isPresent());
        active.ifPresent(a -> {
            Views.put(body, "contractAgreementId", a.contractAgreementId);
            Views.put(body, "contractDefinitionId", a.contractDefinitionId);
        });
        return body;
    }

    /** Input of create (D12, D38). */
    public record CreateInput(
            String contractNegotiationId,
            String assetId,
            String providerId,
            String consumerId,
            String contractOfferId,
            String resourceName,
            String providerName,
            String consumerName,
            String humanReadable,
            String hash) {}

    /** D12: creates the Provider-side usage contract offer (CREATED). */
    public Map<String, Object> create(String agreementId, String definitionId, CreateInput in) {
        conflictOnDuplicate(() -> tx.execute(s -> {
            if (store.agreementTaken(agreementId)) {
                throw ApiException.conflict("The contractAgreementId already belongs to a usage contract.");
            }
            Instant now = Times.now();
            UsageContract c = store.find(in.contractNegotiationId()).orElse(null);
            if (c != null && (c.side != Side.PROVIDER || c.establishmentStatus != EstablishmentStatus.INITIATED)) {
                throw ApiException.conflict("The usage contract is not in a state that allows creating an offer.");
            }
            boolean isNew = c == null;
            if (isNew) {
                c = new UsageContract();
                c.contractNegotiationId = in.contractNegotiationId();
                c.side = Side.PROVIDER;
                c.createdDate = now;
            }
            c.contractAgreementId = agreementId;
            c.contractDefinitionId = definitionId;
            c.contractOfferId = in.contractOfferId();
            c.assetId = in.assetId();
            c.providerId = in.providerId();
            c.consumerId = in.consumerId();
            c.resourceName = in.resourceName();
            c.providerName = in.providerName();
            c.consumerName = in.consumerName();
            c.humanReadable = in.humanReadable();
            c.offerHash = in.hash();
            c.establishment(EstablishmentStatus.CREATED);
            c.lastUpdatedDate = now;
            if (isNew) {
                store.insert(c);
            } else {
                save(c);
            }
            outbox.notifyConnector(
                    NotificationType.OFFER_CREATED,
                    c.contractNegotiationId,
                    offerCreated(c, agreementId, definitionId));
            return c;
        }));
        return Views.confirmation(agreementId, definitionId, EstablishmentStatus.CREATED);
    }

    /** The payload of the OFFER_CREATED notification to the connector. */
    private static Map<String, Object> offerCreated(UsageContract c, String agreementId, String definitionId) {
        Map<String, Object> offer = new LinkedHashMap<>();
        offer.put("contractNegotiationId", c.contractNegotiationId);
        offer.put("contractAgreementId", agreementId);
        offer.put("contractDefinitionId", definitionId);
        Views.put(offer, "contractOfferId", c.contractOfferId);
        offer.put("assetId", c.assetId);
        offer.put("providerId", c.providerId);
        offer.put("consumerId", c.consumerId);
        offer.put("createdDate", Times.format(c.createdDate));
        offer.put("humanReadable", c.humanReadable);
        offer.put("hash", c.offerHash);
        return offer;
    }

    /** Input of the Consumer-side offer receipt (D12). */
    public record OfferInput(
            String humanReadable,
            String hash,
            String assetId,
            String providerId,
            String consumerId,
            String contractAgreementId,
            String resourceName,
            String providerName,
            String consumerName) {}

    /** D12, D33: the UI backend first, then the Consumer-side record. */
    public Map<String, Object> receiveOffer(String id, OfferInput in) {
        if (store.find(id).isPresent()) {
            throw ApiException.conflict("A usage contract offer exists for this contractNegotiationId.");
        }
        int status = neighbours.createOfferPresentation(id, in.humanReadable(), in.hash());
        if (status == 409) {
            throw ApiException.conflict("A usage contract offer exists for this contractNegotiationId.");
        }
        if (status < 200 || status >= 300) {
            throw new DependencyException(Neighbours.UI_BACKEND, DependencyException.Kind.CLIENT_ERROR, status);
        }
        conflictOnDuplicate(() -> tx.execute(s -> {
            Instant now = Times.now();
            UsageContract c = new UsageContract();
            c.contractNegotiationId = id;
            c.side = Side.CONSUMER;
            c.contractAgreementId = in.contractAgreementId();
            c.assetId = in.assetId();
            c.providerId = in.providerId();
            c.consumerId = in.consumerId();
            c.resourceName = in.resourceName();
            c.providerName = in.providerName();
            c.consumerName = in.consumerName();
            c.humanReadable = in.humanReadable();
            c.offerHash = in.hash();
            c.offerStatus = OfferStatus.CREATED;
            c.establishment(EstablishmentStatus.CREATED);
            c.createdDate = now;
            c.lastUpdatedDate = now;
            store.insert(c);
            return c;
        }));
        return Views.initiated(id);
    }

    /** D14, D42, D33: the Consumer's accept (sign, store, /signed/true) or reject (/signed/false). */
    public Map<String, Object> decide(String id, boolean accept) {
        UsageContract c = tx.execute(s -> {
            UsageContract r = store.find(id)
                    .orElseThrow(() ->
                            ApiException.notFound("No usage contract offer exists for this contractNegotiationId."));
            Instant now = Times.now();
            if (r.side != Side.CONSUMER
                    || r.offerStatus != OfferStatus.CREATED
                    || r.establishmentStatus != EstablishmentStatus.CREATED
                    || r.decisionRunning(now, settings.decisionMarkerSeconds)) {
                throw ApiException.conflict("The usage contract offer is not open for a decision.");
            }
            r.decisionStartedAt = now;
            save(r);
            return r;
        });
        try {
            return accept ? accept(c) : reject(c);
        } catch (DependencyException | ApiException e) {
            clearMarker(id);
            throw e;
        }
    }

    private Map<String, Object> accept(UsageContract c) {
        ObjectNode subject = mapper.createObjectNode();
        subject.put("contractNegotiationId", c.contractNegotiationId);
        putIf(subject, "assetId", c.assetId);
        putIf(subject, "providerId", c.providerId);
        putIf(subject, "consumerId", c.consumerId);
        putIf(subject, "contractAgreementId", c.contractAgreementId);
        subject.put("offerHash", c.offerHash);
        JsonNode signed = neighbours.sign(neighbours.issue(subject));
        neighbours.store(signed);
        neighbours.signed(c.contractNegotiationId, true);
        String credential = mapper.writeValueAsString(signed);
        tx.executeWithoutResult(s -> {
            Instant now = Times.now();
            c.decisionStartedAt = null;
            c.offerStatus = OfferStatus.ACCEPTED;
            c.establishment(EstablishmentStatus.FINALIZING);
            c.processStatus = ProcessStatus.ACCEPTED;
            c.consumerSignatureDate = now;
            c.consumerCredential = credential;
            c.lastUpdatedDate = now;
            save(c);
            outbox.notifyConnector(
                    NotificationType.USAGE_CONTRACT_OFFER_SIGNED,
                    c.contractNegotiationId,
                    Map.of("credential", signed));
        });
        return Views.initiated(c.contractNegotiationId);
    }

    private Map<String, Object> reject(UsageContract c) {
        neighbours.signed(c.contractNegotiationId, false);
        tx.executeWithoutResult(s -> {
            c.decisionStartedAt = null;
            c.offerStatus = OfferStatus.REJECTED;
            c.establishment(EstablishmentStatus.TERMINATED);
            c.lastUpdatedDate = Times.now();
            save(c);
        });
        return Views.initiated(c.contractNegotiationId);
    }

    private void clearMarker(String id) {
        try {
            tx.executeWithoutResult(s -> store.find(id).ifPresent(r -> {
                if (r.decisionStartedAt != null) {
                    r.decisionStartedAt = null;
                    store.update(r);
                }
            }));
        } catch (RuntimeException e) {
            LOG.atError().addKeyValue("contractNegotiationId", id).log("could not clear the decision marker");
        }
    }

    /** D6, D40: PATCH .../status with FINALIZED or TERMINATED. */
    public Map<String, Object> changeStatus(String agreementId, String definitionId, EstablishmentStatus target) {
        UsageContract c = tx.execute(s -> {
            UsageContract r = store.findByAgreement(agreementId)
                    .orElseThrow(() -> ApiException.notFound("No usage contract exists for this contractAgreementId."));
            if (target == EstablishmentStatus.FINALIZED) {
                if (r.establishmentStatus == EstablishmentStatus.FINALIZED) {
                    return r;
                }
                if (r.side == Side.PROVIDER
                        && r.establishmentStatus == EstablishmentStatus.FINALIZING
                        && r.providerSignatureDate != null) {
                    r.establishment(EstablishmentStatus.FINALIZED);
                    r.lastUpdatedDate = Times.now();
                    save(r);
                    return r;
                }
                throw ApiException.conflict("The usage contract cannot be finalized in its current state.");
            }
            if (r.establishmentStatus == EstablishmentStatus.INITIATED
                    || r.establishmentStatus == EstablishmentStatus.CREATED
                    || r.establishmentStatus == EstablishmentStatus.FINALIZING) {
                r.establishment(EstablishmentStatus.TERMINATED);
                r.decisionStartedAt = null;
                r.lastUpdatedDate = Times.now();
                save(r);
                return r;
            }
            throw ApiException.conflict("The usage contract cannot be terminated in its current state.");
        });
        return Views.confirmation(c.contractAgreementId, definitionId, c.establishmentStatus);
    }

    /** D16: accepts a credential for validation and validates it asynchronously. */
    public Map<String, Object> submitForValidation(String id, String credentialJson) {
        tx.executeWithoutResult(s -> {
            UsageContract c = store.find(id)
                    .orElseThrow(
                            () -> ApiException.notFound("No usage contract exists for this contractNegotiationId."));
            if (!expectsValidation(c)) {
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", id)
                        .addKeyValue("reason", "DUPLICATE_OR_REPLAYED_SUBMISSION")
                        .log("verification refused");
                throw ApiException.conflict(
                        "The usage contract does not expect a credential now (duplicate or replayed submission).");
            }
            c.validationResult = ValidationResult.PENDING;
            c.rejectionReason = null;
            c.validationDetail = null;
            c.validatedAt = null;
            c.receivedCredential = credentialJson;
            if (c.side == Side.PROVIDER) {
                c.establishment(EstablishmentStatus.FINALIZING);
            }
            c.lastUpdatedDate = Times.now();
            save(c);
            outbox.validate(id);
        });
        return Views.initiated(id);
    }

    static boolean expectsValidation(UsageContract c) {
        boolean failed = c.validationResult == ValidationResult.FAILED;
        if (c.side == Side.PROVIDER) {
            return (c.establishmentStatus == EstablishmentStatus.CREATED && c.validationResult == null)
                    || (c.establishmentStatus == EstablishmentStatus.FINALIZING && failed);
        }
        return c.establishmentStatus == EstablishmentStatus.FINALIZING && (c.validationResult == null || failed);
    }

    void save(UsageContract c) {
        if (!store.update(c)) {
            throw ApiException.conflict("The usage contract was changed by another request. Try again.");
        }
    }

    static <T> T conflictOnDuplicate(java.util.function.Supplier<T> work) {
        try {
            return work.get();
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("A usage contract with this identity exists.");
        }
    }

    private static void putIf(ObjectNode n, String k, String v) {
        if (v != null) {
            n.put(k, v);
        }
    }
}
