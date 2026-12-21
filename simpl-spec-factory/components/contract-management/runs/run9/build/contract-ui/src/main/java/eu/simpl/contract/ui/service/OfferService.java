package eu.simpl.contract.ui.service;

import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourClient;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.domain.OfferStatus;
import eu.simpl.contract.ui.store.ContractOfferStore;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

/**
 * The offer presentation and the Consumer's decision (D3, D9, D14, D56): the Contract Manager is asked
 * first and the copy changes only after its 200.
 */
@Service
public class OfferService {

    public static final String MANAGER_UNAVAILABLE = "Contract Manager unavailable";
    static final String NOT_FOUND = "Usage contract offer not found";

    private final ContractOfferStore store;
    private final NeighbourClient manager;
    private final Clock clock;

    public OfferService(ContractOfferStore store, NeighbourClient contractManagerClient, Clock clock) {
        this.store = store;
        this.manager = contractManagerClient;
        this.clock = clock;
    }

    /** @throws ApiException 409 when an offer exists for this id (D12) */
    public void create(String contractNegotiationId, String humanReadable, String hash) {
        Instant now = clock.instant();
        ContractOffer offer =
                new ContractOffer(contractNegotiationId, humanReadable, hash, OfferStatus.CREATED, now, now, 0);
        if (!store.insert(offer)) {
            throw ApiException.conflict("An offer for this contractNegotiationId already exists");
        }
    }

    public ContractOffer get(String contractNegotiationId) {
        return store.find(contractNegotiationId).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
    }

    public List<ContractOffer> page(int page, int size) {
        return store.page(page, size);
    }

    public long count() {
        return store.count();
    }

    /** PATCH ACCEPTED or REJECTED (D14): 404, 409, 500, or the new status. */
    public OfferStatus decide(String contractNegotiationId, OfferStatus decision) {
        ContractOffer offer = get(contractNegotiationId);
        if (offer.status() != OfferStatus.CREATED) {
            throw ApiException.conflict("The usage contract offer is no longer CREATED");
        }
        askManager(contractNegotiationId, ContractOffer.managerOperation(decision));
        if (!store.decide(contractNegotiationId, offer.version(), decision, clock.instant())) {
            throw ApiException.conflict("The usage contract offer changed meanwhile");
        }
        return decision;
    }

    /** The timeout of one offer (D15): reject at the Contract Manager first, then TERMINATED. */
    public boolean terminate(ContractOffer offer) {
        askManager(offer.contractNegotiationId(), "reject");
        return store.decide(offer.contractNegotiationId(), offer.version(), OfferStatus.TERMINATED, clock.instant());
    }

    private void askManager(String contractNegotiationId, String operation) {
        NeighbourResponse response;
        try {
            response = manager.call(
                    CallKind.REQUEST,
                    HttpMethod.PATCH,
                    "/contractOffers/{id}/{operation}",
                    null,
                    contractNegotiationId,
                    operation);
        } catch (NeighbourException e) {
            throw ApiException.serverError(MANAGER_UNAVAILABLE);
        }
        if (response.status() == 404) {
            throw ApiException.notFound(NOT_FOUND);
        }
        if (response.status() == 409) {
            throw ApiException.conflict("The Contract Manager refused the decision in the current state");
        }
        if (!response.is2xx()) {
            throw ApiException.serverError(MANAGER_UNAVAILABLE);
        }
    }
}
