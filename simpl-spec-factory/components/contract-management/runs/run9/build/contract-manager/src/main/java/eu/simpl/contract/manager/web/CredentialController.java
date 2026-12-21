package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.EstablishmentService;
import eu.simpl.contract.manager.service.ProviderSigningService;
import eu.simpl.contract.manager.service.Requests;
import eu.simpl.contract.manager.service.VerificationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Offer creation, Provider signing and validation trigger (D12, D16, D18, D38, D40, D53). */
@RestController
public class CredentialController {

    private static final String BASE =
            "/contract/v1/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}";

    private final EstablishmentService establishment;
    private final ProviderSigningService signing;
    private final VerificationService verification;

    public CredentialController(
            EstablishmentService establishment, ProviderSigningService signing, VerificationService verification) {
        this.establishment = establishment;
        this.signing = signing;
        this.verification = verification;
    }

    @PostMapping(BASE + "/create")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) JsonNode body) {
        String agreementId = PathIds.agreement(contractAgreementId);
        String definitionId = PathIds.definition(contractDefinitionId);
        Requests.CreateOffer request = BodyRules.createOffer(body, true);
        establishment.createOffer(agreementId, definitionId, request);
        return Views.confirmation(agreementId, definitionId, EstablishmentStatus.CREATED);
    }

    @PostMapping(BASE + "/issue")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> issue(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) JsonNode body) {
        String agreementId = PathIds.agreement(contractAgreementId);
        String definitionId = PathIds.definition(contractDefinitionId);
        if (body != null && !body.isNull() && !body.isMissingNode()) {
            BodyRules.createOffer(body, false);
        }
        UsageContract record = signing.issue(agreementId, definitionId);
        return Views.confirmation(record.contractAgreementId, definitionId, record.establishmentStatus);
    }

    @PutMapping("/contract/v1/verifications/{contractNegotiationId}")
    public Map<String, Object> verify(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) JsonNode body) {
        String id = PathIds.negotiation(contractNegotiationId);
        if (body == null || !body.isObject()) {
            throw ApiException.badRequest("body", "must be a verifiable credential JSON object");
        }
        List<eu.simpl.contract.common.web.FieldProblem> problems = new ArrayList<>();
        for (String field : List.of("@context", "type", "issuer", "credentialSubject")) {
            JsonNode value = body.get(field);
            if (value == null || value.isNull()) {
                problems.add(new eu.simpl.contract.common.web.FieldProblem(field, "is required"));
            }
        }
        if (!problems.isEmpty()) {
            throw ApiException.badRequest(problems);
        }
        verification.submit(id, body);
        return Views.initiated(id);
    }
}
