package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.OfferStatus;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.Page;
import eu.simpl.contract.manager.store.UsageContractStore;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.node.ObjectNode;

/** Existence check, offer creation and receipt, establishment status and agreement reads (D6, D11, D12, D40, D46). */
@Service
public class EstablishmentService {

    static final String NOT_FOUND = "Usage contract not found";

    private final UsageContractStore store;
    private final Outbox outbox;
    private final Neighbours neighbours;
    private final Json json;
    private final Clock clock;
    private final TransactionTemplate tx;

    public EstablishmentService(
            UsageContractStore store,
            Outbox outbox,
            Neighbours neighbours,
            Json json,
            Clock clock,
            TransactionTemplate tx) {
        this.store = store;
        this.outbox = outbox;
        this.neighbours = neighbours;
        this.json = json;
        this.clock = clock;
        this.tx = tx;
    }

    /** Result of the existence check: the active usage contract found, if any. */
    public record ExistenceResult(
            boolean activeContractFound, String contractAgreementId, String contractDefinitionId) {}

    public ExistenceResult existenceCheck(String contractNegotiationId, Requests.ExistenceCheck c) {
        return tx.execute(status -> {
            Instant now = clock.instant();
            List<UsageContract> active = store.findActive(
                    c.consumerId(),
                    c.assetId(),
                    contractNegotiationId,
                    c.contractAgreementId(),
                    c.contractDefinitionId(),
                    c.providerId());
            Optional<UsageContract> found = active.stream().findFirst();
            Optional<UsageContract> existing = store.find(contractNegotiationId);
            if (existing.isEmpty()) {
                UsageContract record = UsageContract.create(contractNegotiationId, Side.PROVIDER, now);
                record.consumerId = c.consumerId();
                record.assetId = c.assetId();
                record.providerId = c.providerId();
                record.establish(found.isPresent() ? EstablishmentStatus.TERMINATED : EstablishmentStatus.INITIATED);
                store.insert(record);
            } else if (found.isPresent()
                    && existing.get().side == Side.PROVIDER
                    && existing.get().establishmentStatus == EstablishmentStatus.INITIATED) {
                UsageContract record = existing.get();
                record.establish(EstablishmentStatus.TERMINATED);
                record.lastUpdatedDate = now;
                store.update(record);
            }
            ExistenceResult result = new ExistenceResult(
                    found.isPresent(),
                    found.map(u -> u.contractAgreementId).orElse(null),
                    found.map(u -> u.contractDefinitionId).orElse(null));
            ObjectNode payload = json.object();
            payload.put("activeContractFound", result.activeContractFound());
            if (result.contractAgreementId() != null) {
                payload.put("contractAgreementId", result.contractAgreementId());
            }
            outbox.notifyConnector("EXISTENCE_CHECK_COMPLETED", contractNegotiationId, payload);
            return result;
        });
    }

    /** Provider side create (D12, D38): 201 with CREATED, or 409. */
    public void createOffer(String contractAgreementId, String contractDefinitionId, Requests.CreateOffer r) {
        tx.executeWithoutResult(status -> {
            Instant now = clock.instant();
            if (store.findByAgreement(contractAgreementId).isPresent()) {
                throw ApiException.conflict("The contractAgreementId already belongs to a usage contract");
            }
            Optional<UsageContract> existing = store.find(r.contractNegotiationId());
            if (existing.isPresent()
                    && (existing.get().side != Side.PROVIDER
                            || existing.get().establishmentStatus != EstablishmentStatus.INITIATED)) {
                throw ApiException.conflict("The usage contract is not in a state that allows creating an offer");
            }
            UsageContract record =
                    existing.orElseGet(() -> UsageContract.create(r.contractNegotiationId(), Side.PROVIDER, now));
            record.contractAgreementId = contractAgreementId.toLowerCase(java.util.Locale.ROOT);
            record.contractDefinitionId = contractDefinitionId;
            record.contractOfferId = r.contractOfferId();
            record.assetId = r.assetId();
            record.providerId = r.providerId();
            record.consumerId = r.consumerId();
            record.resourceName = r.resourceName();
            record.providerName = r.providerName();
            record.consumerName = r.consumerName();
            record.humanReadable = r.humanReadable();
            record.offerHash = r.hash();
            record.establish(EstablishmentStatus.CREATED);
            record.lastUpdatedDate = now;
            if (existing.isPresent()) {
                store.update(record);
            } else {
                store.insert(record);
            }
            outbox.notifyConnector("OFFER_CREATED", record.contractNegotiationId, offerPayload(record));
        });
    }

    private ObjectNode offerPayload(UsageContract r) {
        ObjectNode payload = json.object();
        payload.put("contractNegotiationId", r.contractNegotiationId);
        payload.put("contractAgreementId", r.contractAgreementId);
        payload.put("contractDefinitionId", r.contractDefinitionId);
        if (r.contractOfferId != null) {
            payload.put("contractOfferId", r.contractOfferId);
        }
        payload.put("assetId", r.assetId);
        payload.put("providerId", r.providerId);
        payload.put("consumerId", r.consumerId);
        payload.put("createdDate", r.createdDate.toString());
        payload.put("humanReadable", r.humanReadable);
        payload.put("hash", r.offerHash);
        return payload;
    }

    /** Consumer side receipt (D12): UI backend first, then the record (D33). */
    public void receiveOffer(String contractNegotiationId, Requests.ReceivedOffer r) {
        if (store.find(contractNegotiationId).isPresent()) {
            throw ApiException.conflict("An offer for this contractNegotiationId already exists");
        }
        ObjectNode presentation = json.object();
        presentation.put("humanReadable", r.humanReadable());
        presentation.put("hash", r.hash());
        NeighbourResponse response;
        try {
            response = neighbours
                    .contractUi()
                    .call(
                            CallKind.REQUEST,
                            HttpMethod.POST,
                            "/contractOffers/{id}",
                            json.write(presentation),
                            contractNegotiationId);
        } catch (NeighbourException e) {
            throw ApiException.serverError(Details.CONTRACT_UI);
        }
        if (!response.is2xx() && response.status() != 409) {
            throw ApiException.serverError(Details.CONTRACT_UI);
        }
        tx.executeWithoutResult(status -> {
            Instant now = clock.instant();
            UsageContract record = UsageContract.create(contractNegotiationId, Side.CONSUMER, now);
            record.humanReadable = r.humanReadable();
            record.offerHash = r.hash();
            record.assetId = r.assetId();
            record.providerId = r.providerId();
            record.consumerId = r.consumerId();
            record.contractAgreementId = r.contractAgreementId() == null
                    ? null
                    : r.contractAgreementId().toLowerCase(java.util.Locale.ROOT);
            record.resourceName = r.resourceName();
            record.providerName = r.providerName();
            record.consumerName = r.consumerName();
            record.offerStatus = OfferStatus.CREATED;
            record.establish(EstablishmentStatus.CREATED);
            if (record.contractAgreementId != null
                    && store.findByAgreement(record.contractAgreementId).isPresent()) {
                throw ApiException.conflict("The contractAgreementId already belongs to a usage contract");
            }
            store.insert(record);
        });
    }

    /** PATCH .../status (D6, D40). @return the record after the change */
    public UsageContract updateStatus(
            String contractAgreementId, String contractDefinitionId, EstablishmentStatus target) {
        return tx.execute(status -> {
            UsageContract record = byAgreement(contractAgreementId, contractDefinitionId);
            EstablishmentStatus current = record.establishmentStatus;
            if (target == EstablishmentStatus.TERMINATED) {
                if (record.isFinal()) {
                    throw ApiException.conflict("The usage contract is already " + current);
                }
                record.establish(EstablishmentStatus.TERMINATED);
            } else if (current == EstablishmentStatus.FINALIZED) {
                return record;
            } else if (record.side == Side.PROVIDER
                    && current == EstablishmentStatus.FINALIZING
                    && record.providerSignatureDate != null) {
                record.establish(EstablishmentStatus.FINALIZED);
            } else {
                throw ApiException.conflict("The usage contract cannot be finalized in state " + current);
            }
            record.decisionStartedAt = null;
            record.lastUpdatedDate = clock.instant();
            store.update(record);
            return record;
        });
    }

    public UsageContract byAgreement(String contractAgreementId, String contractDefinitionId) {
        UsageContract record = store.findByAgreement(contractAgreementId)
                .orElseThrow(() -> ApiException.notFound("No usage contract for this contractAgreementId"));
        if (contractDefinitionId != null
                && record.contractDefinitionId != null
                && !record.contractDefinitionId.equals(contractDefinitionId)) {
            throw ApiException.notFound("No usage contract for this contractDefinitionId");
        }
        return record;
    }

    /** The signed usage contract (the Provider's VC) of D19 and D40. */
    public String signedUsageContract(String contractAgreementId) {
        UsageContract record = byAgreement(contractAgreementId, null);
        if (record.providerVc == null) {
            throw ApiException.notFound("No signed usage contract exists yet");
        }
        return record.providerVc;
    }

    public Page<UsageContract> billingSearch(
            String contractDefinitionId, String assetId, String providerId, String consumerId, int page, int size) {
        return store.listActiveForBilling(contractDefinitionId, assetId, providerId, consumerId, page, size);
    }
}
