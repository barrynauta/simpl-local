package eu.simpl.contract.manager.api;

import static eu.simpl.contract.manager.config.ManagerConfiguration.BASE;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.JsonBody;
import eu.simpl.contract.common.Patterns;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.EstablishmentService;
import eu.simpl.contract.manager.store.Page;
import eu.simpl.contract.manager.store.SearchFilter;
import eu.simpl.contract.manager.store.UsageContractRepository;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Connector-facing agreement operations (D11, D40, D46, D54), connector API key (D50). */
@RestController
@RequestMapping(BASE + "/agreements")
public class AgreementController {

    private final EstablishmentService establishment;
    private final UsageContractRepository contracts;

    public AgreementController(EstablishmentService establishment, UsageContractRepository contracts) {
        this.establishment = establishment;
        this.contracts = contracts;
    }

    /** Existence check (D11). */
    @PostMapping("/{contractNegotiationId}/search")
    public Map<String, Object> existenceCheck(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) JsonNode json) {
        String id = Requests.negotiationId(contractNegotiationId);
        JsonBody body = JsonBody.of(json)
                .allowOnly("contractAgreementId", "contractDefinitionId", "assetId", "providerId", "consumerId");
        SearchFilter filter = new SearchFilter(
                body.requiredString("consumerId", Patterns.PARTICIPANT_ID),
                body.requiredString("assetId", Patterns.ID),
                body.optionalString("providerId", Patterns.PARTICIPANT_ID),
                body.optionalString("contractDefinitionId", Patterns.ID),
                Requests.optionalUuid(body, "contractAgreementId"));
        body.validate();
        Optional<UsageContract> active = establishment.existenceCheck(id, filter);
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("activeContractFound", active.isPresent());
        active.ifPresent(a -> {
            answer.put("contractAgreementId", a.contractAgreementId.toString());
            if (a.contractDefinitionId != null) {
                answer.put("contractDefinitionId", a.contractDefinitionId);
            }
        });
        return answer;
    }

    /** Billing read (D46): active Provider-side usage contracts, paged. */
    @PostMapping("/search")
    public Map<String, Object> search(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestBody(required = false) JsonNode json) {
        int pageNumber = Requests.page(page);
        int pageSize = Requests.size(size);
        SearchFilter filter = new SearchFilter(null, null, null, null, null);
        if (json != null && !json.isMissingNode() && !json.isNull()) {
            JsonBody body = JsonBody.of(json).allowOnly("contractDefinitionId", "assetId", "providerId", "consumerId");
            filter = new SearchFilter(
                    body.optionalString("consumerId", Patterns.PARTICIPANT_ID),
                    body.optionalString("assetId", Patterns.ID),
                    body.optionalString("providerId", Patterns.PARTICIPANT_ID),
                    body.optionalString("contractDefinitionId", Patterns.ID),
                    null);
            body.validate();
        }
        Page<UsageContract> result = contracts.searchActiveProvider(filter, pageNumber, pageSize);
        List<Map<String, Object>> items = result.items().stream()
                .map(c -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("contractAgreementId", c.contractAgreementId.toString());
                    item.put("consumerId", c.consumerId);
                    return item;
                })
                .toList();
        return Views.page(items, pageNumber, pageSize, result.totalItems());
    }

    @GetMapping("/{contractAgreementId}")
    public Map<String, Object> agreement(@PathVariable String contractAgreementId) {
        UUID id = Requests.agreementId(contractAgreementId);
        return Views.agreement(establishment.byAgreement(id, null));
    }

    /** The Provider's usage contract VC as JSON, or as text/plain when asked (D19, D54). */
    @GetMapping("/{contractAgreementId}/file")
    public ResponseEntity<byte[]> file(
            @PathVariable String contractAgreementId,
            @RequestHeader(value = HttpHeaders.ACCEPT, required = false) String accept) {
        UUID id = Requests.agreementId(contractAgreementId);
        UsageContract record = establishment.byAgreement(id, null);
        if (record.providerCredential == null) {
            throw ApiException.notFound("No signed usage contract exists yet");
        }
        MediaType type = wantsText(accept) ? MediaType.TEXT_PLAIN : MediaType.APPLICATION_JSON;
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT)
                .body(record.providerCredential.getBytes(StandardCharsets.UTF_8));
    }

    static boolean wantsText(String accept) {
        if (accept == null || accept.isBlank()) {
            return false;
        }
        List<MediaType> types = MediaType.parseMediaTypes(accept);
        types = new java.util.ArrayList<>(types);
        types.sort(
                java.util.Comparator.comparingDouble(MediaType::getQualityValue).reversed());
        for (MediaType type : types) {
            if (type.isCompatibleWith(MediaType.APPLICATION_JSON) && !type.isWildcardType()) {
                return false;
            }
            if (type.isCompatibleWith(MediaType.TEXT_PLAIN) && !type.isWildcardType()) {
                return true;
            }
        }
        return false;
    }

    /** Consumer confirmation or termination (D6, D40). */
    @PatchMapping("/{contractAgreementId}/definitions/{contractDefinitionId}/status")
    public Map<String, Object> status(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) JsonNode json) {
        UUID agreement = Requests.agreementId(contractAgreementId);
        String definition = Requests.definitionId(contractDefinitionId);
        JsonBody body = JsonBody.of(json).allowOnly("status");
        String status = body.requiredString("status", java.util.regex.Pattern.compile("^(FINALIZED|TERMINATED)$"));
        body.validate();
        UsageContract record = establishment.changeStatus(agreement, definition, EstablishmentStatus.valueOf(status));
        return Views.confirmation(record, definition, record.establishmentStatus);
    }
}
