package eu.simpl.contract.manager.api;

import static eu.simpl.contract.manager.config.ManagerConfiguration.BASE;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.JsonBody;
import eu.simpl.contract.common.Patterns;
import eu.simpl.contract.manager.service.EstablishmentService;
import eu.simpl.contract.manager.service.OfferDecisionService;
import eu.simpl.contract.manager.service.ReceivedOffer;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Offer receipt on the Consumer side (D12) and the offer decision from the UI backend (D14). */
@RestController
@RequestMapping(BASE + "/contractOffers/{contractNegotiationId}")
public class OfferController {

    private static final Pattern CREATED = Pattern.compile("^CREATED$");

    private final EstablishmentService establishment;
    private final OfferDecisionService decisions;

    public OfferController(EstablishmentService establishment, OfferDecisionService decisions) {
        this.establishment = establishment;
        this.decisions = decisions;
    }

    @PostMapping
    public Map<String, Object> receive(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) JsonNode json) {
        String id = Requests.negotiationId(contractNegotiationId);
        JsonBody body = JsonBody.of(json)
                .allowOnly(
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
        String humanReadable = body.requiredString("humanReadable", null);
        String hash = body.requiredString("hash", Patterns.HASH);
        body.optionalString("status", CREATED);
        ReceivedOffer offer = new ReceivedOffer(
                id,
                humanReadable,
                hash,
                body.optionalString("assetId", Patterns.ID),
                body.optionalString("providerId", Patterns.PARTICIPANT_ID),
                body.optionalString("consumerId", Patterns.PARTICIPANT_ID),
                Requests.optionalUuid(body, "contractAgreementId"),
                body.text("resourceName", Requests.NAME_MAX, false),
                body.text("providerName", Requests.NAME_MAX, false),
                body.text("consumerName", Requests.NAME_MAX, false));
        Requests.checkOffer(body, humanReadable, hash);
        body.validate();
        establishment.receiveOffer(offer);
        return Views.initiated(id);
    }

    @PatchMapping("/{operation}")
    public Map<String, Object> decide(@PathVariable String contractNegotiationId, @PathVariable String operation) {
        String id = Requests.negotiationId(contractNegotiationId);
        switch (operation) {
            case "accept" -> decisions.accept(id);
            case "reject" -> decisions.reject(id);
            default -> throw ApiException.badRequest("operation", "Must be accept or reject");
        }
        return Views.initiated(id);
    }
}
