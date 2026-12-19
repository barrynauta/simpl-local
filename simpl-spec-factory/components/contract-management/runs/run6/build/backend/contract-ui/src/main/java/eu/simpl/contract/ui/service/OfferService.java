package eu.simpl.contract.ui.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.common.PageResponse;
import eu.simpl.contract.common.Paging;
import eu.simpl.contract.ui.config.UiProperties;
import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.domain.OfferStatus;
import eu.simpl.contract.ui.persistence.ContractOfferRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Presentation of the usage contract offer and the offer decision (D3, D9, D14): every change goes to the Contract
 * Manager first; the copy changes only after it answered 200.
 */
@Service
public class OfferService {

    private final ContractOfferRepository repository;
    private final Neighbour contractManager;
    private final Clock clock;
    private final String frontendUrl;

    public OfferService(
            ContractOfferRepository repository, Neighbour contractManager, Clock clock, UiProperties props) {
        this.repository = repository;
        this.contractManager = contractManager;
        this.clock = clock;
        this.frontendUrl = props.frontendUrl();
    }

    Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    /** POST /contractOffers/{id} from the Contract Manager: answers the front end page (D56). */
    public String create(String negotiationId, String humanReadable, String hash) {
        if (!repository.insertIfAbsent(ContractOffer.created(negotiationId, humanReadable, hash, now()))) {
            throw ApiException.conflict("A usage contract offer exists for this contractNegotiationId");
        }
        return frontendUrl + "/contractOffers/" + negotiationId;
    }

    public PageResponse<Map<String, Object>> list(Paging paging) {
        return new PageResponse<>(
                repository.page(paging.size(), paging.offset()).stream()
                        .map(OfferService::view)
                        .toList(),
                paging.page(),
                paging.size(),
                repository.count());
    }

    public Map<String, Object> get(String negotiationId) {
        return view(find(negotiationId));
    }

    ContractOffer find(String negotiationId) {
        return repository.find(negotiationId).orElseThrow(() -> ApiException.notFound("Usage contract offer"));
    }

    /** PATCH /contractOffers/{id}/{ACCEPTED|REJECTED} (D14, SIMPL-32505/AC4). */
    public OfferStatus decide(String negotiationId, OfferStatus decision) {
        ContractOffer offer = find(negotiationId);
        if (!offer.isOpen()) {
            throw ApiException.conflict("The usage contract offer is not open for a decision");
        }
        callManager(negotiationId, decision.managerOperation());
        if (!repository.changeStatus(negotiationId, OfferStatus.CREATED, decision, now())) {
            throw ApiException.conflict("The usage contract offer changed at the same time");
        }
        return decision;
    }

    /** The offer timeout (D15): Contract Manager reject first, then the copy becomes TERMINATED. */
    public boolean terminate(ContractOffer offer) {
        callManager(offer.contractNegotiationId(), "reject");
        return repository.changeStatus(
                offer.contractNegotiationId(), OfferStatus.CREATED, OfferStatus.TERMINATED, now());
    }

    void callManager(String negotiationId, String operation) {
        NeighbourResponse res = contractManager.patch(
                contractManager.uri("/contractOffers/{id}/{operation}", null, negotiationId, operation));
        if (res.status() == 404) {
            throw ApiException.notFound("Usage contract offer");
        }
        if (res.status() == 409) {
            throw ApiException.conflict("The Contract Manager refused the decision in the current state");
        }
        contractManager.expectSuccess(res);
    }

    static Map<String, Object> view(ContractOffer o) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("contractNegotiationId", o.contractNegotiationId());
        v.put("humanReadable", o.humanReadable());
        v.put("hash", o.hash());
        v.put("status", o.status().name());
        v.put("createdDate", o.createdDate().toString());
        v.put("lastUpdatedDate", o.lastUpdatedDate().toString());
        return v;
    }
}
