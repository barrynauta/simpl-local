package eu.simpl.contract.ui.web;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Caller;
import eu.simpl.contract.common.JsonInput;
import eu.simpl.contract.common.OperationSpec;
import eu.simpl.contract.common.PageResponse;
import eu.simpl.contract.common.Paging;
import eu.simpl.contract.common.TextRules;
import eu.simpl.contract.ui.config.UiConfig;
import eu.simpl.contract.ui.domain.OfferStatus;
import eu.simpl.contract.ui.service.OfferService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/** Operations of the Contract UI backend (D9, D12, D14, D21, D36(12) to (16), D54, D56). */
@RestController
@RequestMapping("/contract-ui/v1")
public class OfferController {

    private static final String NEGOTIATION = "contractNegotiationId";

    private final OfferService offers;
    private final ObjectMapper mapper;

    public OfferController(OfferService offers, ObjectMapper mapper) {
        this.offers = offers;
        this.mapper = mapper;
    }

    @PostMapping("/contractOffers/{contractNegotiationId}")
    @ResponseStatus(HttpStatus.CREATED)
    @OperationSpec(body = OperationSpec.Body.JSON_REQUIRED)
    public Map<String, Object> create(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) byte[] body) {
        path(contractNegotiationId);
        JsonInput in = JsonInput.parse(mapper, body, true).allowOnly(Set.of("humanReadable", "hash", "status"));
        String humanReadable = in.string("humanReadable", true, null, TextRules.HUMAN_READABLE_MAX);
        String hash = in.string("hash", true, TextRules.HASH, 64);
        String status = in.string("status", false, null, 16);
        if (status != null && !"CREATED".equals(status)) {
            in.addViolation("status", "must be CREATED when given");
        }
        TextRules.checkOffer(in, humanReadable, hash);
        in.done();
        Caller.requireKey(UiConfig.CONTRACT_MANAGER);
        return Map.of("offerUrl", offers.create(contractNegotiationId, humanReadable, hash));
    }

    @GetMapping("/contractOffers")
    @OperationSpec
    public PageResponse<Map<String, Object>> list(HttpServletRequest request) {
        Paging paging = Paging.from(request.getParameterMap(), Set.of("page", "size"));
        Caller.requireRead();
        return offers.list(paging);
    }

    @GetMapping("/contractOffers/{contractNegotiationId}")
    @OperationSpec
    public Map<String, Object> get(HttpServletRequest request, @PathVariable String contractNegotiationId) {
        path(contractNegotiationId);
        Paging.from(request.getParameterMap(), Set.of());
        Caller.requireRead();
        return offers.get(contractNegotiationId);
    }

    @PatchMapping("/contractOffers/{contractNegotiationId}/{operation}")
    @OperationSpec
    public Map<String, Object> decide(@PathVariable String contractNegotiationId, @PathVariable String operation) {
        path(contractNegotiationId);
        if (!OfferStatus.isDecision(operation)) {
            throw ApiException.badRequest("operation", "must be ACCEPTED or REJECTED");
        }
        Caller.requireWrite();
        OfferStatus status = offers.decide(contractNegotiationId, OfferStatus.valueOf(operation));
        return Map.of(NEGOTIATION, contractNegotiationId, "status", status.name());
    }

    static void path(String negotiationId) {
        if (!TextRules.ID.matcher(negotiationId).matches()) {
            throw ApiException.badRequest(NEGOTIATION, "does not match " + TextRules.ID.pattern());
        }
    }
}
