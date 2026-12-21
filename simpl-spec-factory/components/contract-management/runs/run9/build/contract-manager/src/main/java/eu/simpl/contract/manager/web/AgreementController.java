package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.text.JsonFields;
import eu.simpl.contract.common.text.Patterns;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.EstablishmentService;
import eu.simpl.contract.manager.service.Requests;
import eu.simpl.contract.manager.store.Page;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Connector-facing agreement operations (D11, D19, D22, D40, D46, D54). */
@RestController
@RequestMapping("/contract/v1/agreements")
public class AgreementController {

    private final EstablishmentService establishment;

    public AgreementController(EstablishmentService establishment) {
        this.establishment = establishment;
    }

    @PostMapping("/{contractNegotiationId}/search")
    public Map<String, Object> existenceCheck(
            @PathVariable String contractNegotiationId,
            @RequestParam MultiValueMap<String, String> query,
            @RequestBody(required = false) JsonNode body) {
        String id = PathIds.negotiation(contractNegotiationId);
        Paging.single(query, Set.of());
        JsonFields f = JsonFields.of(body)
                .allowOnly(
                        Set.of("consumerId", "assetId", "contractAgreementId", "contractDefinitionId", "providerId"));
        Requests.ExistenceCheck check = new Requests.ExistenceCheck(
                f.required("consumerId", Patterns.PARTICIPANT_ID),
                f.required("assetId", Patterns.ID),
                f.optional("contractAgreementId", Patterns.UUID),
                f.optional("contractDefinitionId", Patterns.ID),
                f.optional("providerId", Patterns.PARTICIPANT_ID));
        f.done();
        EstablishmentService.ExistenceResult result = establishment.existenceCheck(id, check);
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("activeContractFound", result.activeContractFound());
        if (result.contractAgreementId() != null) {
            v.put("contractAgreementId", result.contractAgreementId());
        }
        if (result.contractDefinitionId() != null) {
            v.put("contractDefinitionId", result.contractDefinitionId());
        }
        return v;
    }

    @PostMapping("/search")
    public Map<String, Object> billingSearch(
            @RequestParam MultiValueMap<String, String> query, @RequestBody(required = false) JsonNode body) {
        Map<String, String> params = Paging.single(query, Set.of("page", "size"));
        int page = Paging.page(params.get("page"));
        int size = Paging.size(params.get("size"));
        JsonFields f = JsonFields.ofOptional(body)
                .allowOnly(Set.of("contractDefinitionId", "assetId", "providerId", "consumerId"));
        String definition = f.optional("contractDefinitionId", Patterns.ID);
        String asset = f.optional("assetId", Patterns.ID);
        String provider = f.optional("providerId", Patterns.PARTICIPANT_ID);
        String consumer = f.optional("consumerId", Patterns.PARTICIPANT_ID);
        f.done();
        Page<UsageContract> result = establishment.billingSearch(definition, asset, provider, consumer, page, size);
        return Views.page(result, c -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("contractAgreementId", c.contractAgreementId);
            item.put("consumerId", c.consumerId);
            return item;
        });
    }

    @GetMapping("/{contractAgreementId}")
    public Map<String, Object> get(@PathVariable String contractAgreementId) {
        return Views.agreement(establishment.byAgreement(PathIds.agreement(contractAgreementId), null));
    }

    @GetMapping("/{contractAgreementId}/file")
    public ResponseEntity<byte[]> file(@PathVariable String contractAgreementId, HttpServletRequest request) {
        String vc = establishment.signedUsageContract(PathIds.agreement(contractAgreementId));
        MediaType type = wantsText(request) ? MediaType.TEXT_PLAIN : MediaType.APPLICATION_JSON;
        return ResponseEntity.ok().contentType(type).header("Vary", "Accept").body(vc.getBytes(StandardCharsets.UTF_8));
    }

    /** text/plain only when the caller accepts it and not JSON (D54). */
    static boolean wantsText(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        if (accept == null) {
            return false;
        }
        List<MediaType> types = MediaType.parseMediaTypes(accept);
        boolean json =
                types.stream().anyMatch(t -> t.isCompatibleWith(MediaType.APPLICATION_JSON) && !t.isWildcardType());
        boolean text = types.stream().anyMatch(t -> t.includes(MediaType.TEXT_PLAIN) && !t.isWildcardType());
        return text && !json;
    }

    @PatchMapping("/{contractAgreementId}/definitions/{contractDefinitionId}/status")
    public Map<String, Object> status(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) JsonNode body) {
        String agreementId = PathIds.agreement(contractAgreementId);
        String definitionId = PathIds.definition(contractDefinitionId);
        JsonFields f = JsonFields.of(body).allowOnly(Set.of("status"));
        String status = f.text("status", true);
        if (status != null && !status.equals("FINALIZED") && !status.equals("TERMINATED")) {
            f.addProblem("status", "must be FINALIZED or TERMINATED");
        }
        f.done();
        UsageContract record =
                establishment.updateStatus(agreementId, definitionId, EstablishmentStatus.valueOf(status));
        String definition = record.contractDefinitionId != null ? record.contractDefinitionId : definitionId;
        return Views.confirmation(record.contractAgreementId, definition, record.establishmentStatus);
    }
}
