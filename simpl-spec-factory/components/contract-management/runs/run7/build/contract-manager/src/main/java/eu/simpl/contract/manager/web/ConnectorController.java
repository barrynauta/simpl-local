package eu.simpl.contract.manager.web;

import static eu.simpl.contract.common.json.JsonBody.pathId;
import static eu.simpl.contract.common.json.JsonBody.pathUuid;
import static eu.simpl.contract.manager.config.ManagerConfig.BASE;

import eu.simpl.contract.common.json.JsonBody;
import eu.simpl.contract.common.text.Hashes;
import eu.simpl.contract.common.text.HtmlPolicy;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.Params;
import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.service.EstablishmentService;
import eu.simpl.contract.manager.service.EstablishmentService.CreateInput;
import eu.simpl.contract.manager.service.EstablishmentService.OfferInput;
import eu.simpl.contract.manager.service.EstablishmentService.SearchInput;
import eu.simpl.contract.manager.service.QueryService;
import eu.simpl.contract.manager.service.SigningService;
import eu.simpl.contract.manager.store.ContractStore;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** The connector-facing operations (D4): connector language, API key (D26, D50). */
@RestController
public class ConnectorController {
    static final int ONE_MIB = 1024 * 1024;
    private final EstablishmentService establishment;
    private final QueryService query;
    private final SigningService signing;
    private final ContractStore store;
    private final ObjectMapper mapper;

    public ConnectorController(
            EstablishmentService establishment,
            QueryService query,
            SigningService signing,
            ContractStore store,
            ObjectMapper mapper) {
        this.establishment = establishment;
        this.query = query;
        this.signing = signing;
        this.store = store;
        this.mapper = mapper;
    }

    @PostMapping(BASE + "/agreements/{contractNegotiationId}/search")
    public ResponseEntity<Object> existenceCheck(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) String raw) {
        String id = pathId("contractNegotiationId", contractNegotiationId);
        JsonBody b = JsonBody.parse(mapper, raw, true)
                .allowOnly("consumerId", "assetId", "contractAgreementId", "contractDefinitionId", "providerId");
        String consumerId = b.participant("consumerId", true);
        String assetId = b.id("assetId", true);
        Map<String, String> extra = new LinkedHashMap<>();
        extra.put("contractAgreementId", b.uuid("contractAgreementId", false));
        extra.put("contractDefinitionId", b.id("contractDefinitionId", false));
        extra.put("providerId", b.participant("providerId", false));
        b.validate();
        return Params.json(200, establishment.existenceCheck(id, new SearchInput(consumerId, assetId, extra)));
    }

    @PostMapping(BASE + "/agreements/search")
    public ResponseEntity<Object> billingSearch(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            @RequestBody(required = false) String raw) {
        int p = Params.integer(page, "page", 0, 0, Integer.MAX_VALUE / Params.MAX_SIZE);
        int s = Params.integer(size, "size", 20, 1, Params.MAX_SIZE);
        JsonBody b = JsonBody.parse(mapper, raw, false)
                .allowOnly("contractDefinitionId", "assetId", "providerId", "consumerId");
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("contractDefinitionId", b.id("contractDefinitionId", false));
        filters.put("assetId", b.id("assetId", false));
        filters.put("providerId", b.participant("providerId", false));
        filters.put("consumerId", b.participant("consumerId", false));
        b.validate();
        return Params.json(200, query.searchActive(filters, p, s));
    }

    @GetMapping(BASE + "/agreements/{contractAgreementId}")
    public ResponseEntity<Object> agreement(@PathVariable String contractAgreementId) {
        return Params.json(200, query.agreement(pathUuid("contractAgreementId", contractAgreementId)));
    }

    @GetMapping(BASE + "/agreements/{contractAgreementId}/file")
    public ResponseEntity<byte[]> file(
            @PathVariable String contractAgreementId,
            @RequestHeader(value = "Accept", required = false) String accept) {
        String vc = query.file(pathUuid("contractAgreementId", contractAgreementId));
        MediaType type = wantsText(accept) ? MediaType.TEXT_PLAIN : MediaType.APPLICATION_JSON;
        return ResponseEntity.ok().contentType(type).body(vc.getBytes(StandardCharsets.UTF_8));
    }

    /** text/plain only when the caller asks for it and does not take JSON (D54). */
    static boolean wantsText(String accept) {
        if (accept == null) {
            return false;
        }
        for (MediaType m : MediaType.parseMediaTypes(accept)) {
            if (m.getQualityValue() > 0 && m.isCompatibleWith(MediaType.APPLICATION_JSON) && !m.isWildcardType()) {
                return false;
            }
        }
        for (MediaType m : MediaType.parseMediaTypes(accept)) {
            if (m.getQualityValue() > 0
                    && m.getType().equals("text")
                    && m.getSubtype().equals("plain")) {
                return true;
            }
        }
        return false;
    }

    @PatchMapping(BASE + "/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status")
    public ResponseEntity<Object> status(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) String raw) {
        String a = pathUuid("contractAgreementId", contractAgreementId);
        String d = pathId("contractDefinitionId", contractDefinitionId);
        JsonBody b = JsonBody.parse(mapper, raw, true).allowOnly("status");
        String status = b.string("status", true, java.util.regex.Pattern.compile("^(FINALIZED|TERMINATED)$"), 1, 16);
        b.validate();
        return Params.json(200, establishment.changeStatus(a, d, EstablishmentStatus.valueOf(status)));
    }

    @PostMapping(BASE + "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create")
    public ResponseEntity<Object> create(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) String raw) {
        String a = pathUuid("contractAgreementId", contractAgreementId);
        String d = pathId("contractDefinitionId", contractDefinitionId);
        CreateInput in = createInput(JsonBody.parse(mapper, raw, true));
        return Params.json(201, establishment.create(a, d, in));
    }

    CreateInput createInput(JsonBody b) {
        b.allowOnly(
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
        CreateInput in = new CreateInput(
                b.id("contractNegotiationId", true),
                b.id("assetId", true),
                b.participant("providerId", true),
                b.participant("consumerId", true),
                b.id("contractOfferId", false),
                b.text("resourceName", false, 1, 256),
                b.text("providerName", false, 1, 256),
                b.text("consumerName", false, 1, 256),
                humanReadable(b),
                b.string("hash", true, JsonBody.HASH, 64, 64));
        checkHash(b, in.humanReadable(), in.hash());
        b.validate();
        return in;
    }

    @PostMapping(BASE + "/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue")
    public ResponseEntity<Object> issue(
            @PathVariable String contractAgreementId,
            @PathVariable String contractDefinitionId,
            @RequestBody(required = false) String raw) {
        String a = pathUuid("contractAgreementId", contractAgreementId);
        String d = pathId("contractDefinitionId", contractDefinitionId);
        if (raw != null && !raw.isBlank()) {
            createInput(JsonBody.parse(mapper, raw, true));
        }
        var c = store.findByAgreement(a)
                .orElseThrow(() -> ApiException.notFound("No usage contract exists for this contractAgreementId."));
        if (!SigningService.readyToSign(c)) {
            throw ApiException.conflict("The usage contract is not ready for Provider signing.");
        }
        signing.sign(c.contractNegotiationId);
        return Params.json(
                201, eu.simpl.contract.manager.service.Views.confirmation(a, d, EstablishmentStatus.FINALIZING));
    }

    @PutMapping(BASE + "/verifications/{contractNegotiationId}")
    public ResponseEntity<Object> verify(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) String raw) {
        String id = pathId("contractNegotiationId", contractNegotiationId);
        JsonBody b = JsonBody.parse(mapper, raw, true);
        JsonNode vc = b.node();
        for (String f : new String[] {"@context", "type", "issuer", "credentialSubject"}) {
            if (!b.has(f)) {
                b.error(f, "Required field is missing.");
            }
        }
        b.validate();
        return Params.json(200, establishment.submitForValidation(id, mapper.writeValueAsString(vc)));
    }

    @PostMapping(BASE + "/contractOffers/{contractNegotiationId}")
    public ResponseEntity<Object> receiveOffer(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) String raw) {
        String id = pathId("contractNegotiationId", contractNegotiationId);
        JsonBody b = JsonBody.parse(mapper, raw, true)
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
        String hr = humanReadable(b);
        String hash = b.string("hash", true, JsonBody.HASH, 64, 64);
        String status = b.string("status", false, java.util.regex.Pattern.compile("^CREATED$"), 1, 16);
        OfferInput in = new OfferInput(
                hr,
                hash,
                b.id("assetId", false),
                b.participant("providerId", false),
                b.participant("consumerId", false),
                b.uuid("contractAgreementId", false),
                b.text("resourceName", false, 1, 256),
                b.text("providerName", false, 1, 256),
                b.text("consumerName", false, 1, 256));
        if (status == null && b.has("status") && b.errors().isEmpty()) {
            b.error("status", "Only CREATED is allowed.");
        }
        checkHash(b, hr, hash);
        b.validate();
        return Params.json(200, establishment.receiveOffer(id, in));
    }

    /** humanReadable: 1 MiB at most (D31), HTML allow list (D30). */
    static String humanReadable(JsonBody b) {
        String hr = b.string("humanReadable", true, null, 1, ONE_MIB);
        if (hr != null && hr.getBytes(StandardCharsets.UTF_8).length > ONE_MIB) {
            b.error("humanReadable", "Must be at most 1 MiB.");
            return null;
        }
        if (hr != null && !HtmlPolicy.isAllowed(hr)) {
            b.error("humanReadable", "Contains HTML outside the allowed elements and attributes.");
            return null;
        }
        return hr;
    }

    static void checkHash(JsonBody b, String humanReadable, String hash) {
        if (humanReadable != null
                && hash != null
                && !Hashes.sha256(humanReadable).equals(hash)) {
            b.error("hash", "Does not match the SHA-256 of humanReadable.");
        }
    }
}
