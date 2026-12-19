package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Caller;
import eu.simpl.contract.common.JsonInput;
import eu.simpl.contract.common.OperationSpec;
import eu.simpl.contract.common.PageResponse;
import eu.simpl.contract.common.Paging;
import eu.simpl.contract.common.TextRules;
import eu.simpl.contract.manager.config.CmConfig;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.EstablishmentService;
import eu.simpl.contract.manager.service.OfferDecisionService;
import eu.simpl.contract.manager.service.ProviderSigningService;
import eu.simpl.contract.manager.service.QueryService;
import eu.simpl.contract.manager.service.Requests;
import eu.simpl.contract.manager.service.ValidationService;
import eu.simpl.contract.manager.service.Views;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Connector-facing operations, API key only (D4, D50): connector language stays here. */
@RestController
@RequestMapping("/contract/v1")
public class ConnectorController {

    private static final String NEGOTIATION = "contractNegotiationId";
    private static final String AGREEMENT = "contractAgreementId";
    private static final String DEFINITION = "contractDefinitionId";

    private final EstablishmentService establishment;
    private final OfferDecisionService decisions;
    private final ProviderSigningService providerSigning;
    private final ValidationService validation;
    private final QueryService queries;
    private final ObjectMapper mapper;

    public ConnectorController(
            EstablishmentService establishment,
            OfferDecisionService decisions,
            ProviderSigningService providerSigning,
            ValidationService validation,
            QueryService queries,
            ObjectMapper mapper) {
        this.establishment = establishment;
        this.decisions = decisions;
        this.providerSigning = providerSigning;
        this.validation = validation;
        this.queries = queries;
        this.mapper = mapper;
    }

    @PostMapping("/agreements/{contractNegotiationId}/search")
    @OperationSpec(body = OperationSpec.Body.JSON_REQUIRED)
    public Map<String, Object> existenceCheck(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) byte[] body) {
        Inputs.path(NEGOTIATION, contractNegotiationId, TextRules.ID);
        Requests.Search search = Inputs.search(mapper, body);
        Caller.requireKey(CmConfig.CONNECTOR);
        EstablishmentService.SearchResult result = establishment.search(contractNegotiationId, search);
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("activeContractFound", result.activeContractFound());
        if (result.contractAgreementId() != null) {
            answer.put(AGREEMENT, result.contractAgreementId());
        }
        if (result.contractDefinitionId() != null) {
            answer.put(DEFINITION, result.contractDefinitionId());
        }
        return answer;
    }

    @PostMapping("/agreements/search")
    @OperationSpec(body = OperationSpec.Body.JSON_OPTIONAL)
    public PageResponse<Map<String, Object>> billingSearch(
            HttpServletRequest request, @RequestBody(required = false) byte[] body) {
        Paging paging = Paging.from(request.getParameterMap(), Set.of("page", "size"));
        JsonInput in = Inputs.billingFilters(mapper, body);
        Map<String, String> filters = new LinkedHashMap<>();
        for (String[] f : List.of(
                new String[] {DEFINITION, "contract_definition_id"},
                new String[] {"assetId", "asset_id"},
                new String[] {"providerId", "provider_id"},
                new String[] {"consumerId", "consumer_id"})) {
            boolean participant = f[0].endsWith("erId");
            String value =
                    in.string(f[0], false, participant ? TextRules.PARTICIPANT_ID : TextRules.ID, TextRules.ID_MAX);
            if (value != null) {
                filters.put(f[1], value);
            }
        }
        in.done();
        Caller.requireKey(CmConfig.CONNECTOR);
        return queries.activeAgreements(filters, paging);
    }

    @GetMapping("/agreements/{contractAgreementId}")
    @OperationSpec
    public Map<String, Object> agreement(@PathVariable String contractAgreementId) {
        Inputs.path(AGREEMENT, contractAgreementId, TextRules.UUID);
        Caller.requireKey(CmConfig.CONNECTOR);
        return Views.agreement(establishment.byAgreement(contractAgreementId, null));
    }

    @GetMapping("/agreements/{contractAgreementId}/file")
    @OperationSpec(textAllowed = true)
    public ResponseEntity<byte[]> file(
            @PathVariable String contractAgreementId, @RequestHeader(name = "Accept", required = false) String accept) {
        Inputs.path(AGREEMENT, contractAgreementId, TextRules.UUID);
        Caller.requireKey(CmConfig.CONNECTOR);
        UsageContract record = establishment.byAgreement(contractAgreementId, null);
        boolean available = record.isProvider()
                ? record.getProviderSignatureDate() != null
                : record.getEstablishmentStatus() == EstablishmentStatus.FINALIZED;
        if (!available || record.getProviderCredential() == null) {
            throw ApiException.notFound("Signed usage contract");
        }
        MediaType type = wantsText(accept) ? MediaType.TEXT_PLAIN : MediaType.APPLICATION_JSON;
        return ResponseEntity.ok()
                .contentType(type)
                .body(record.getProviderCredential().getBytes(StandardCharsets.UTF_8));
    }

    static boolean wantsText(String accept) {
        if (accept == null) {
            return false;
        }
        List<MediaType> types = MediaType.parseMediaTypes(accept);
        org.springframework.util.MimeTypeUtils.sortBySpecificity(types);
        for (MediaType t : types) {
            if (t.includes(MediaType.APPLICATION_JSON)) {
                return false;
            }
            if (t.isCompatibleWith(MediaType.TEXT_PLAIN)) {
                return true;
            }
        }
        return false;
    }

    @PostMapping("/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create")
    @ResponseStatus(HttpStatus.CREATED)
    @OperationSpec(body = OperationSpec.Body.JSON_REQUIRED)
    public Map<String, Object> create(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) byte[] body) {
        Inputs.path(AGREEMENT, contractAgreementId, TextRules.UUID);
        Inputs.path(DEFINITION, contractDefinitionId, TextRules.ID);
        Requests.Create create = Inputs.create(mapper, body, true);
        Caller.requireKey(CmConfig.CONNECTOR);
        UsageContract record = establishment.create(contractAgreementId, contractDefinitionId, create);
        return confirmation(contractAgreementId, contractDefinitionId, record.getEstablishmentStatus());
    }

    @PostMapping("/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue")
    @ResponseStatus(HttpStatus.CREATED)
    @OperationSpec(body = OperationSpec.Body.JSON_OPTIONAL)
    public Map<String, Object> issue(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) byte[] body) {
        Inputs.path(AGREEMENT, contractAgreementId, TextRules.UUID);
        Inputs.path(DEFINITION, contractDefinitionId, TextRules.ID);
        if (body != null && body.length > 0) {
            Inputs.create(mapper, body, false);
        }
        Caller.requireKey(CmConfig.CONNECTOR);
        UsageContract record = establishment.byAgreement(contractAgreementId, contractDefinitionId);
        if (!record.isProvider()) {
            throw ApiException.notFound("Usage contract");
        }
        UsageContract signed = providerSigning.sign(record);
        return confirmation(contractAgreementId, contractDefinitionId, signed.getEstablishmentStatus());
    }

    @PatchMapping("/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status")
    @OperationSpec(body = OperationSpec.Body.JSON_REQUIRED)
    public Map<String, Object> status(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) byte[] body) {
        Inputs.path(AGREEMENT, contractAgreementId, TextRules.UUID);
        Inputs.path(DEFINITION, contractDefinitionId, TextRules.ID);
        JsonInput in = JsonInput.parse(mapper, body, true).allowOnly(Set.of("status"));
        EstablishmentStatus target = in.enumValue("status", true, EstablishmentStatus.class);
        if (target != null && target != EstablishmentStatus.FINALIZED && target != EstablishmentStatus.TERMINATED) {
            in.addViolation("status", "must be FINALIZED or TERMINATED");
        }
        in.done();
        Caller.requireKey(CmConfig.CONNECTOR);
        UsageContract record = establishment.changeStatus(contractAgreementId, contractDefinitionId, target);
        return confirmation(contractAgreementId, contractDefinitionId, record.getEstablishmentStatus());
    }

    @PutMapping("/verifications/{contractNegotiationId}")
    @OperationSpec(body = OperationSpec.Body.JSON_REQUIRED)
    public Map<String, Object> verify(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) byte[] body) {
        Inputs.path(NEGOTIATION, contractNegotiationId, TextRules.ID);
        ObjectNode credential = JsonInput.parse(mapper, body, true).node();
        JsonInput check = JsonInput.parse(mapper, body, true);
        for (String field : List.of("@context", "type", "issuer", "credentialSubject")) {
            if (!credential.has(field) || credential.get(field).isNull()) {
                check.addViolation(field, "is required");
            }
        }
        check.done();
        Caller.requireKey(CmConfig.CONNECTOR);
        validation.start(contractNegotiationId, credential);
        return Map.of(NEGOTIATION, contractNegotiationId, "status", "INITIATED");
    }

    @PostMapping("/contractOffers/{contractNegotiationId}")
    @OperationSpec(body = OperationSpec.Body.JSON_REQUIRED)
    public Map<String, Object> receiveOffer(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) byte[] body) {
        Inputs.path(NEGOTIATION, contractNegotiationId, TextRules.ID);
        Requests.Offer offer = Inputs.offer(mapper, body);
        Caller.requireKey(CmConfig.CONNECTOR);
        establishment.receiveOffer(contractNegotiationId, offer);
        return Map.of(NEGOTIATION, contractNegotiationId, "status", "INITIATED");
    }

    @PatchMapping("/contractOffers/{contractNegotiationId}/{operation}")
    @OperationSpec
    public Map<String, Object> decide(@PathVariable String contractNegotiationId, @PathVariable String operation) {
        Inputs.path(NEGOTIATION, contractNegotiationId, TextRules.ID);
        if (!"accept".equals(operation) && !"reject".equals(operation)) {
            throw ApiException.badRequest("operation", "must be accept or reject");
        }
        Caller.requireKey(CmConfig.UI_BACKEND);
        decisions.decide(contractNegotiationId, "accept".equals(operation));
        return Map.of(NEGOTIATION, contractNegotiationId, "status", "INITIATED");
    }

    @GetMapping("/reporting/contractStatistics")
    @OperationSpec
    public Map<String, Object> statistics(HttpServletRequest request) {
        Paging.from(request.getParameterMap(), Set.of());
        Caller.requireKey(CmConfig.MONITORING);
        return queries.statistics();
    }

    static Map<String, Object> confirmation(String agreementId, String definitionId, EstablishmentStatus status) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(AGREEMENT, agreementId);
        body.put(DEFINITION, definitionId);
        body.put("status", status.name());
        return body;
    }
}
