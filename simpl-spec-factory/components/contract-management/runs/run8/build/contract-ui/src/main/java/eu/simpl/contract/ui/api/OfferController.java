package eu.simpl.contract.ui.api;

import static eu.simpl.contract.ui.config.UiConfiguration.BASE;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.ContentRules;
import eu.simpl.contract.common.Hashes;
import eu.simpl.contract.common.JsonBody;
import eu.simpl.contract.common.Patterns;
import eu.simpl.contract.common.Times;
import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.domain.OfferStatus;
import eu.simpl.contract.ui.service.OfferService;
import eu.simpl.contract.ui.store.OfferRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** The UI backend operations (D12, D14, D36 items 12 to 16, D54, D56). */
@RestController
@RequestMapping(BASE + "/contractOffers")
public class OfferController {

    private static final Pattern CREATED = Pattern.compile("^CREATED$");

    private final OfferService service;
    private final OfferRepository offers;

    public OfferController(OfferService service, OfferRepository offers) {
        this.service = service;
        this.offers = offers;
    }

    @GetMapping
    public Map<String, Object> list(
            @RequestParam(required = false) String page, @RequestParam(required = false) String size) {
        int pageNumber = integer("page", page, 0, 0, Integer.MAX_VALUE / 100);
        int pageSize = integer("size", size, 20, 1, 100);
        List<Map<String, Object>> items = offers.page(pageNumber, pageSize).stream()
                .map(OfferController::view)
                .toList();
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("items", items);
        answer.put("page", pageNumber);
        answer.put("size", pageSize);
        answer.put("totalItems", offers.count());
        return answer;
    }

    @GetMapping("/{contractNegotiationId}")
    public Map<String, Object> get(@PathVariable String contractNegotiationId) {
        return view(service.find(negotiationId(contractNegotiationId)));
    }

    @PostMapping("/{contractNegotiationId}")
    public ResponseEntity<Map<String, Object>> create(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) JsonNode json) {
        String id = negotiationId(contractNegotiationId);
        JsonBody body = JsonBody.of(json).allowOnly("humanReadable", "hash", "status");
        String humanReadable = body.requiredString("humanReadable", null);
        String hash = body.requiredString("hash", Patterns.HASH);
        body.optionalString("status", CREATED);
        if (humanReadable != null) {
            if (ContentRules.exceedsHumanReadableLimit(humanReadable)) {
                body.error("humanReadable", "Larger than 1 MiB");
            } else if (!ContentRules.isAllowedHtml(humanReadable)) {
                body.error("humanReadable", "Contains HTML outside the allow list");
            } else if (hash != null && !Hashes.sha256Hex(humanReadable).equals(hash)) {
                body.error("hash", "Does not match the SHA-256 of humanReadable");
            }
        }
        body.validate();
        String offerUrl = service.create(id, humanReadable, hash);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("offerUrl", offerUrl));
    }

    @PatchMapping("/{contractNegotiationId}/{operation}")
    public Map<String, Object> decide(@PathVariable String contractNegotiationId, @PathVariable String operation) {
        String id = negotiationId(contractNegotiationId);
        OfferStatus decision =
                switch (operation) {
                    case "ACCEPTED" -> OfferStatus.ACCEPTED;
                    case "REJECTED" -> OfferStatus.REJECTED;
                    default -> throw ApiException.badRequest("operation", "Must be ACCEPTED or REJECTED");
                };
        OfferStatus status = service.decide(id, decision);
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("contractNegotiationId", id);
        answer.put("status", status.name());
        return answer;
    }

    static Map<String, Object> view(ContractOffer offer) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("contractNegotiationId", offer.contractNegotiationId());
        v.put("humanReadable", offer.humanReadable());
        v.put("hash", offer.hash());
        v.put("status", offer.status().name());
        v.put("createdDate", Times.format(offer.createdDate()));
        v.put("lastUpdatedDate", Times.format(offer.lastUpdatedDate()));
        return v;
    }

    static String negotiationId(String value) {
        if (value == null || !Patterns.ID.matcher(value).matches()) {
            throw ApiException.badRequest("contractNegotiationId", "Does not match " + Patterns.ID.pattern());
        }
        MDC.put("contractNegotiationId", value);
        return value;
    }

    static int integer(String name, String value, int fallback, int min, int max) {
        if (value == null) {
            return fallback;
        }
        try {
            int number = Integer.parseInt(value);
            if (number < min || number > max) {
                throw ApiException.badRequest(name, "Must be between " + min + " and " + max);
            }
            return number;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(name, "Must be an integer");
        }
    }
}
