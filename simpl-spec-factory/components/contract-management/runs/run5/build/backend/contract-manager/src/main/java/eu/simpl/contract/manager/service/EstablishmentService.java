package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.manager.client.ConnectorNotifier;
import eu.simpl.contract.manager.client.PartyClient;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.persistence.UsageContractRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** The connector-facing establishment steps on both sides: existence check, create, offer receipt, status (D6). */
@Service
public class EstablishmentService {

    /** The answer of the existence check (D11). */
    public record SearchResult(boolean activeContractFound, String contractAgreementId, String contractDefinitionId) {}

    private final UsageContractRepository repository;
    private final ConnectorNotifier notifier;
    private final PartyClient parties;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;
    private final Clock clock;

    public EstablishmentService(
            UsageContractRepository repository,
            ConnectorNotifier notifier,
            PartyClient parties,
            TransactionTemplate tx,
            ObjectMapper mapper,
            Clock clock) {
        this.repository = repository;
        this.notifier = notifier;
        this.parties = parties;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
    }

    Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    public SearchResult search(String negotiationId, Requests.Search request) {
        return tx.execute(status -> {
            Optional<UsageContract> active =
                    repository.findActive(request.consumerId(), request.assetId(), negotiationId, filters(request));
            UsageContract record = UsageContract.initiated(
                    negotiationId, request.consumerId(), request.assetId(), request.providerId(), now());
            if (active.isEmpty()) {
                // D11: the optional ids name the agreement being negotiated, so PATCH .../status and POST .../issue
                // reach the INITIATED record (D6, D18). With an active contract they name that one and stay off.
                record.setContractAgreementId(request.contractAgreementId());
                record.setContractDefinitionId(request.contractDefinitionId());
            }
            if (!repository.insertIfAbsent(record)) {
                record = repository.find(negotiationId).orElseThrow();
            }
            if (active.isPresent() && record.getEstablishmentStatus() == EstablishmentStatus.INITIATED) {
                record.terminateEstablishment(now());
                updateOrConflict(record);
            }
            SearchResult result = new SearchResult(
                    active.isPresent(),
                    active.map(UsageContract::getContractAgreementId).orElse(null),
                    active.map(UsageContract::getContractDefinitionId).orElse(null));
            ObjectNode payload = mapper.createObjectNode().put("activeContractFound", result.activeContractFound());
            if (result.contractAgreementId() != null) {
                payload.put("contractAgreementId", result.contractAgreementId());
            }
            notifier.notifyAfterCommit(negotiationId, "EXISTENCE_CHECK_COMPLETED", payload);
            return result;
        });
    }

    static Map<String, String> filters(Requests.Search request) {
        Map<String, String> filters = new LinkedHashMap<>();
        if (request.contractAgreementId() != null) {
            filters.put("contract_agreement_id", request.contractAgreementId());
        }
        if (request.contractDefinitionId() != null) {
            filters.put("contract_definition_id", request.contractDefinitionId());
        }
        if (request.providerId() != null) {
            filters.put("provider_id", request.providerId());
        }
        return filters;
    }

    public UsageContract create(String agreementId, String definitionId, Requests.Create request) {
        return tx.execute(status -> {
            String negotiationId = request.contractNegotiationId();
            if (repository.providerAgreementTaken(agreementId, negotiationId)) {
                throw ApiException.conflict("The contractAgreementId already belongs to a usage contract");
            }
            Optional<UsageContract> existing = repository.find(negotiationId);
            if (existing.isPresent() && !existing.get().canBeCreated()) {
                throw ApiException.conflict("The usage contract is not in a state that allows create");
            }
            UsageContract record = existing.orElseGet(() -> UsageContract.providerBlank(negotiationId, now()));
            fill(record, agreementId, definitionId, request);
            record.created(now());
            boolean stored = existing.isPresent() ? repository.update(record) : repository.insertIfAbsent(record);
            if (!stored) {
                throw ApiException.conflict("The usage contract changed at the same time");
            }
            notifier.notifyAfterCommit(negotiationId, "OFFER_CREATED", offerPayload(record));
            return record;
        });
    }

    private static void fill(UsageContract r, String agreementId, String definitionId, Requests.Create q) {
        r.setContractAgreementId(agreementId);
        r.setContractDefinitionId(definitionId);
        r.setContractOfferId(q.contractOfferId());
        r.setAssetId(q.assetId());
        r.setProviderId(q.providerId());
        r.setConsumerId(q.consumerId());
        r.setResourceName(q.resourceName());
        r.setProviderName(q.providerName());
        r.setConsumerName(q.consumerName());
        r.setHumanReadable(q.humanReadable());
        r.setHash(q.hash());
    }

    /** The machine-readable usage contract offer of D12 with the human-readable version of D38. */
    ObjectNode offerPayload(UsageContract r) {
        ObjectNode payload = mapper.createObjectNode()
                .put("contractNegotiationId", r.getContractNegotiationId())
                .put("contractAgreementId", r.getContractAgreementId())
                .put("contractDefinitionId", r.getContractDefinitionId());
        if (r.getContractOfferId() != null) {
            payload.put("contractOfferId", r.getContractOfferId());
        }
        return payload.put("assetId", r.getAssetId())
                .put("providerId", r.getProviderId())
                .put("consumerId", r.getConsumerId())
                .put("createdDate", r.getLastUpdatedDate().toString())
                .put("humanReadable", r.getHumanReadable())
                .put("hash", r.getHash());
    }

    /** Consumer side: the UI backend stores the presentation first, then the record is created (D12, D33). */
    public void receiveOffer(String negotiationId, Requests.Offer offer) {
        if (repository.find(negotiationId).isPresent()) {
            throw ApiException.conflict("A usage contract offer exists for this contractNegotiationId");
        }
        // D12: any failed UI backend call, a 409 included, stores nothing and answers 500. Only a record of this
        // service answers 409 (checked above and by the insert below).
        int status = parties.createPresentation(negotiationId, offer.humanReadable(), offer.hash());
        if (status < 200 || status >= 300) {
            throw ApiException.serverError(ApiException.SERVER_ERROR_DETAIL, null);
        }
        UsageContract record = UsageContract.offerReceived(negotiationId, offer.humanReadable(), offer.hash(), now());
        record.setAssetId(offer.assetId());
        record.setProviderId(offer.providerId());
        record.setConsumerId(offer.consumerId());
        record.setContractAgreementId(offer.contractAgreementId());
        record.setResourceName(offer.resourceName());
        record.setProviderName(offer.providerName());
        record.setConsumerName(offer.consumerName());
        if (!repository.insertIfAbsent(record)) {
            throw ApiException.conflict("A usage contract offer exists for this contractNegotiationId");
        }
    }

    /** PATCH /agreements/{id}/definitions/{id}/status (D6, D40). */
    public UsageContract changeStatus(String agreementId, String definitionId, EstablishmentStatus target) {
        return tx.execute(status -> {
            UsageContract record = byAgreement(agreementId, definitionId);
            if (target == EstablishmentStatus.TERMINATED) {
                if (!record.isEstablishing()) {
                    throw ApiException.conflict("The usage contract is not being established");
                }
                record.terminateEstablishment(now());
                updateOrConflict(record);
            } else if (record.getEstablishmentStatus() != EstablishmentStatus.FINALIZED) {
                if (!record.canBeConfirmed()) {
                    throw ApiException.conflict("The usage contract cannot be finalised in its current state");
                }
                record.finalizeAgreement(now());
                updateOrConflict(record);
            }
            return record;
        });
    }

    /** The record of an agreement id, Provider side first; the definition id must match when the record has one. */
    public UsageContract byAgreement(String agreementId, String definitionId) {
        var records = repository.findByAgreement(agreementId);
        return records.stream()
                .filter(r -> definitionId == null
                        || r.getContractDefinitionId() == null
                        || r.getContractDefinitionId().equals(definitionId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Usage contract"));
    }

    void updateOrConflict(UsageContract record) {
        if (!repository.update(record)) {
            throw ApiException.conflict("The usage contract changed at the same time");
        }
    }
}
