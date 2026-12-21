package eu.simpl.contract.ui.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFailure;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.ui.config.UiProperties;
import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.domain.OfferStatus;
import eu.simpl.contract.ui.store.OfferRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;

/**
 * Offer presentation and the user's decision (D12, D14, D56): every change goes to the Contract Manager first, the
 * copy changes only after its 200 (D3, D33).
 */
@Service
public class OfferService {

    public static final String MANAGER_UNAVAILABLE = "Contract Manager unavailable";
    private static final Logger LOG = LoggerFactory.getLogger(OfferService.class);

    private final OfferRepository offers;
    private final Neighbour contractManager;
    private final UiProperties properties;
    private final Clock clock;

    public OfferService(OfferRepository offers, Neighbour contractManager, UiProperties properties, Clock clock) {
        this.offers = offers;
        this.contractManager = contractManager;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Stores a new presentation (D12).
     *
     * @param contractNegotiationId identity
     * @param humanReadable checked human-readable version
     * @param hash checked hash
     * @return the offerUrl of the front end page (D56)
     */
    public String create(String contractNegotiationId, String humanReadable, String hash) {
        Instant now = clock.instant();
        try {
            offers.insert(new ContractOffer(contractNegotiationId, humanReadable, hash, OfferStatus.CREATED, now, now));
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("An offer for this contractNegotiationId exists");
        }
        String base = properties.frontendUrl();
        return (base.endsWith("/") ? base.substring(0, base.length() - 1) : base) + "/contractOffers/"
                + contractNegotiationId;
    }

    public ContractOffer find(String contractNegotiationId) {
        return offers.find(contractNegotiationId)
                .orElseThrow(() -> ApiException.notFound("No usage contract offer for this contractNegotiationId"));
    }

    /**
     * The user's accept or reject (D14): the Contract Manager first, then the copy.
     *
     * @param contractNegotiationId offer
     * @param decision ACCEPTED or REJECTED
     * @return the new status
     */
    public OfferStatus decide(String contractNegotiationId, OfferStatus decision) {
        ContractOffer offer = find(contractNegotiationId);
        if (offer.status() != OfferStatus.CREATED) {
            throw ApiException.conflict("The usage contract offer is not awaiting a decision");
        }
        NeighbourResponse response = callManager(contractNegotiationId, decision, Neighbour.Mode.REQUEST);
        if (response.status() == 404) {
            throw ApiException.notFound("The Contract Manager does not know this usage contract offer");
        }
        if (response.status() == 409) {
            throw ApiException.conflict("The Contract Manager refused the decision in the current state");
        }
        if (!response.ok()) {
            throw ApiException.internal(MANAGER_UNAVAILABLE);
        }
        if (!offers.changeStatus(contractNegotiationId, OfferStatus.CREATED, decision, clock.instant())) {
            throw ApiException.conflict("The usage contract offer changed meanwhile");
        }
        LOG.atInfo()
                .addKeyValue("contractNegotiationId", contractNegotiationId)
                .addKeyValue("decision", decision)
                .log("Offer decision recorded");
        return decision;
    }

    /**
     * Calls PATCH /contractOffers/{id}/{accept|reject} on the Contract Manager with this service's key.
     *
     * @param contractNegotiationId offer
     * @param decision ACCEPTED or REJECTED
     * @param mode breaker
     * @return the answer
     * @throws ApiException 500 when the Contract Manager fails
     */
    public NeighbourResponse callManager(String contractNegotiationId, OfferStatus decision, Neighbour.Mode mode) {
        try {
            return contractManager.call(
                    mode,
                    HttpMethod.PATCH,
                    "/contractOffers/" + contractNegotiationId + "/" + ContractOffer.managerOperation(decision),
                    null,
                    Map.of("X-Api-Key", properties.managerApiKey()));
        } catch (NeighbourFailure e) {
            LOG.atError()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .addKeyValue("failure", e.kind())
                    .log("The Contract Manager did not answer the offer decision; the offer stays CREATED");
            throw ApiException.internal(MANAGER_UNAVAILABLE);
        }
    }
}
