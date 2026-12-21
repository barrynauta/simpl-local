package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.text.JsonFields;
import eu.simpl.contract.common.text.Patterns;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.service.DecisionService;
import eu.simpl.contract.manager.service.EstablishmentService;
import eu.simpl.contract.manager.service.Requests;
import java.util.Map;
import java.util.Set;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Offer receipt on the Consumer side and the offer decision (D8, D12, D14, D37). */
@RestController
@RequestMapping("/contract/v1/contractOffers/{contractNegotiationId}")
public class OfferController {

    static final Set<String> OFFER_FIELDS = Set.of(
            "humanReadable",
            "hash",
            "status",
            "assetId",
            "providerId",
            "consumerId",
            "contractAgreementId",
            "resourceName",
            "providerName",
            "consumerName");

    private final EstablishmentService establishment;
    private final DecisionService decisions;

    public OfferController(EstablishmentService establishment, DecisionService decisions) {
        this.establishment = establishment;
        this.decisions = decisions;
    }

    @PostMapping
    public Map<String, Object> receive(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) JsonNode body) {
        String id = PathIds.negotiation(contractNegotiationId);
        JsonFields f = JsonFields.of(body).allowOnly(OFFER_FIELDS);
        String[] terms = BodyRules.terms(f, true);
        String status = f.text("status", false);
        if (status != null && !"CREATED".equals(status)) {
            f.addProblem("status", "must be CREATED when present");
        }
        Requests.ReceivedOffer offer = new Requests.ReceivedOffer(
                terms[0],
                terms[1],
                f.optional("assetId", Patterns.ID),
                f.optional("providerId", Patterns.PARTICIPANT_ID),
                f.optional("consumerId", Patterns.PARTICIPANT_ID),
                f.optional("contractAgreementId", Patterns.UUID),
                f.text("resourceName", false, BodyRules.NAME_MAX),
                f.text("providerName", false, BodyRules.NAME_MAX),
                f.text("consumerName", false, BodyRules.NAME_MAX));
        f.done();
        establishment.receiveOffer(id, offer);
        return Views.initiated(id);
    }

    @PatchMapping("/{operation}")
    public Map<String, Object> decide(@PathVariable String contractNegotiationId, @PathVariable String operation) {
        String id = PathIds.negotiation(contractNegotiationId);
        switch (operation) {
            case "accept" -> decisions.accept(id);
            case "reject" -> decisions.reject(id);
            default -> throw ApiException.badRequest("operation", "must be accept or reject");
        }
        return Views.initiated(id);
    }
}
