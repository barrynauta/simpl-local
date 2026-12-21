package eu.simpl.contract.manager.api;

import static eu.simpl.contract.manager.config.ManagerConfiguration.BASE;

import eu.simpl.contract.common.JsonBody;
import eu.simpl.contract.common.Patterns;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.CreateCommand;
import eu.simpl.contract.manager.service.EstablishmentService;
import eu.simpl.contract.manager.service.ProviderSigningService;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Create the usage contract offer (D12, D38) and Provider signing on request (D18, D40, D53). */
@RestController
@RequestMapping(BASE + "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}")
public class CredentialController {

    private final EstablishmentService establishment;
    private final ProviderSigningService signing;

    public CredentialController(EstablishmentService establishment, ProviderSigningService signing) {
        this.establishment = establishment;
        this.signing = signing;
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> create(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) JsonNode json) {
        UUID agreement = Requests.agreementId(contractAgreementId);
        String definition = Requests.definitionId(contractDefinitionId);
        CreateCommand command = parse(agreement, definition, json);
        UsageContract record = establishment.create(command);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Views.confirmation(record, definition, EstablishmentStatus.CREATED));
    }

    @PostMapping("/issue")
    public ResponseEntity<Map<String, Object>> issue(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) JsonNode json) {
        UUID agreement = Requests.agreementId(contractAgreementId);
        String definition = Requests.definitionId(contractDefinitionId);
        if (json != null && !json.isMissingNode() && !json.isNull()) {
            parse(agreement, definition, json);
        }
        UsageContract record = signing.issue(establishment.byAgreement(agreement, definition));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Views.confirmation(record, definition, record.establishmentStatus));
    }

    static CreateCommand parse(UUID agreement, String definition, JsonNode json) {
        JsonBody body = JsonBody.of(json)
                .allowOnly(
                        "contractNegotiationId",
                        "assetId",
                        "providerId",
                        "consumerId",
                        "contractOfferId",
                        "resourceName",
                        "providerName",
                        "consumerName",
                        "humanReadable",
                        "hash");
        String negotiation = body.requiredString("contractNegotiationId", Patterns.ID);
        String humanReadable = body.requiredString("humanReadable", null);
        String hash = body.requiredString("hash", Patterns.HASH);
        CreateCommand command = new CreateCommand(
                agreement,
                definition,
                negotiation,
                body.requiredString("assetId", Patterns.ID),
                body.requiredString("providerId", Patterns.PARTICIPANT_ID),
                body.requiredString("consumerId", Patterns.PARTICIPANT_ID),
                body.optionalString("contractOfferId", Patterns.ID),
                body.text("resourceName", Requests.NAME_MAX, false),
                body.text("providerName", Requests.NAME_MAX, false),
                body.text("consumerName", Requests.NAME_MAX, false),
                humanReadable,
                hash);
        Requests.checkOffer(body, humanReadable, hash);
        body.validate();
        if (negotiation != null) {
            org.slf4j.MDC.put("contractNegotiationId", negotiation);
        }
        return command;
    }
}
