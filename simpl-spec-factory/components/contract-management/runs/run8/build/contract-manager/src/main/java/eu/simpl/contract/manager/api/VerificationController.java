package eu.simpl.contract.manager.api;

import static eu.simpl.contract.manager.config.ManagerConfiguration.BASE;

import eu.simpl.contract.common.JsonBody;
import eu.simpl.contract.manager.service.EstablishmentService;
import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Trigger of the asynchronous validation (D16); the body is a VC and stays open (D36). */
@RestController
public class VerificationController {

    private final EstablishmentService establishment;

    public VerificationController(EstablishmentService establishment) {
        this.establishment = establishment;
    }

    @PutMapping(BASE + "/verifications/{contractNegotiationId}")
    public Map<String, Object> verify(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) JsonNode json) {
        String id = Requests.negotiationId(contractNegotiationId);
        JsonBody body = JsonBody.of(json);
        for (String field : new String[] {"@context", "type", "issuer", "credentialSubject"}) {
            if (!json.has(field) || json.get(field).isNull()) {
                body.error(field, "Required");
            }
        }
        body.validate();
        establishment.startVerification(id, json);
        return Views.initiated(id);
    }
}
