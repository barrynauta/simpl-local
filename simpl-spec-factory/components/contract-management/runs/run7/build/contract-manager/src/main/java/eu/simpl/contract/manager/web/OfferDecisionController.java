package eu.simpl.contract.manager.web;

import static eu.simpl.contract.manager.config.ManagerConfig.BASE;

import eu.simpl.contract.common.json.JsonBody;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.Params;
import eu.simpl.contract.manager.service.EstablishmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** PATCH /contractOffers/{id}/{accept|reject}, called by the Contract UI backend (D8, D14). */
@RestController
public class OfferDecisionController {
    private final EstablishmentService establishment;

    public OfferDecisionController(EstablishmentService establishment) {
        this.establishment = establishment;
    }

    @PatchMapping(BASE + "/contractOffers/{contractNegotiationId}/{operation}")
    public ResponseEntity<Object> decide(@PathVariable String contractNegotiationId, @PathVariable String operation) {
        String id = JsonBody.pathId("contractNegotiationId", contractNegotiationId);
        if (!"accept".equals(operation) && !"reject".equals(operation)) {
            throw ApiException.badRequest("operation", "Must be accept or reject.");
        }
        return Params.json(200, establishment.decide(id, "accept".equals(operation)));
    }
}
