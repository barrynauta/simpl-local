package eu.simpl.contract.ui;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.ApiException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Offer presentation, the Consumer's decision (D14) and the copy that follows the Contract Manager (D3). */
@Service
public class OfferService {
    private final OfferStore store;
    private final ContractManagerClient manager;
    private final String frontendUrl;

    public OfferService(
            OfferStore store, ContractManagerClient manager, @Value("${app.frontend-url}") String frontendUrl) {
        this.store = store;
        this.manager = manager;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
    }

    /** D12, D56: stores the presentation and answers {offerUrl}. */
    public Map<String, Object> create(String id, String humanReadable, String hash) {
        if (!store.insert(id, humanReadable, hash, Times.now())) {
            throw ApiException.conflict("A usage contract offer exists for this contractNegotiationId.");
        }
        return Map.of("offerUrl", frontendUrl + "/contractOffers/" + id);
    }

    public Map<String, Object> get(String id) {
        return find(id).view();
    }

    public Map<String, Object> list(int page, int size) {
        List<Map<String, Object>> items =
                store.page(page, size).stream().map(Offer::view).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("items", items);
        m.put("page", page);
        m.put("size", size);
        m.put("totalItems", store.count());
        return m;
    }

    /** D14: the Contract Manager first; the copy changes only after its 200. */
    public Map<String, Object> decide(String id, Offer.Status target) {
        Offer o = find(id);
        if (o.status() != Offer.Status.CREATED) {
            throw ApiException.conflict("The usage contract offer is no longer CREATED.");
        }
        int status = manager.decide(id, target == Offer.Status.ACCEPTED);
        if (status == 404) {
            throw ApiException.notFound("The Contract Manager does not know this usage contract offer.");
        }
        if (status == 409) {
            throw ApiException.conflict("The usage contract offer is no longer open for a decision.");
        }
        if (status < 200 || status >= 300) {
            throw new DependencyException(
                    ContractManagerClient.NEIGHBOUR, DependencyException.Kind.CLIENT_ERROR, status);
        }
        if (!store.decide(id, target, Times.now())) {
            throw ApiException.conflict("The usage contract offer changed meanwhile.");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("contractNegotiationId", id);
        m.put("status", target.name());
        return m;
    }

    private Offer find(String id) {
        return store.find(id)
                .orElseThrow(
                        () -> ApiException.notFound("No usage contract offer exists for this contractNegotiationId."));
    }
}
