package eu.simpl.contract.ui.web;

import eu.simpl.contract.common.text.HtmlAllowList;
import eu.simpl.contract.common.text.JsonFields;
import eu.simpl.contract.common.text.Patterns;
import eu.simpl.contract.common.text.Sha256;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.domain.OfferStatus;
import eu.simpl.contract.ui.service.OfferService;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** The offer operations of the Contract UI backend (D9, D14, D36 items 12 to 16, D54, D56). */
@RestController
@RequestMapping("/contract-ui/v1/contractOffers")
public class ContractOfferController {

    static final int HUMAN_READABLE_MAX_BYTES = 1024 * 1024;

    private final OfferService offers;
    private final String frontendUrl;

    public ContractOfferController(OfferService offers, @Value("${CONTRACT_UI_FRONTEND_URL}") String frontendUrl) {
        this.offers = offers;
        this.frontendUrl = frontendUrl;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam MultiValueMap<String, String> query) {
        int page = 0;
        int size = 20;
        for (Map.Entry<String, List<String>> e : query.entrySet()) {
            if (e.getValue().size() != 1) {
                throw ApiException.badRequest(e.getKey(), "must be given once");
            }
            switch (e.getKey()) {
                case "page" -> page = number("page", e.getValue().get(0), 0, Integer.MAX_VALUE / 100);
                case "size" -> size = number("size", e.getValue().get(0), 1, 100);
                default -> throw ApiException.badRequest(e.getKey(), "is not a known query parameter");
            }
        }
        Map<String, Object> v = new LinkedHashMap<>();
        v.put(
                "items",
                offers.page(page, size).stream()
                        .map(ContractOfferController::view)
                        .toList());
        v.put("page", page);
        v.put("size", size);
        v.put("totalItems", offers.count());
        return v;
    }

    @GetMapping("/{contractNegotiationId}")
    public Map<String, Object> get(
            @PathVariable String contractNegotiationId, @RequestParam MultiValueMap<String, String> query) {
        if (!query.isEmpty()) {
            throw ApiException.badRequest(query.keySet().iterator().next(), "is not a known query parameter");
        }
        return view(offers.get(id(contractNegotiationId)));
    }

    @PostMapping("/{contractNegotiationId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) JsonNode body) {
        String id = id(contractNegotiationId);
        JsonFields f = JsonFields.of(body).allowOnly(Set.of("humanReadable", "hash", "status"));
        String humanReadable = f.text("humanReadable", true);
        String hash = f.text("hash", true);
        String status = f.text("status", false);
        if (status != null && !"CREATED".equals(status)) {
            f.addProblem("status", "must be CREATED when present");
        }
        checkTerms(f, humanReadable, hash);
        f.done();
        offers.create(id, humanReadable, hash);
        return Map.of("offerUrl", frontendUrl + "/contractOffers/" + id);
    }

    @PatchMapping("/{contractNegotiationId}/{operation}")
    public Map<String, Object> decide(@PathVariable String contractNegotiationId, @PathVariable String operation) {
        String id = id(contractNegotiationId);
        OfferStatus decision =
                switch (operation) {
                    case "ACCEPTED" -> OfferStatus.ACCEPTED;
                    case "REJECTED" -> OfferStatus.REJECTED;
                    default -> throw ApiException.badRequest("operation", "must be ACCEPTED or REJECTED");
                };
        OfferStatus status = offers.decide(id, decision);
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("contractNegotiationId", id);
        v.put("status", status.name());
        return v;
    }

    static void checkTerms(JsonFields f, String humanReadable, String hash) {
        if (humanReadable == null || hash == null) {
            return;
        }
        boolean ok = true;
        if (humanReadable.getBytes(StandardCharsets.UTF_8).length > HUMAN_READABLE_MAX_BYTES) {
            f.addProblem("humanReadable", "must not be larger than 1 MiB");
            ok = false;
        } else if (!HtmlAllowList.isAllowed(humanReadable)) {
            f.addProblem("humanReadable", "contains HTML outside the allowed list");
            ok = false;
        }
        if (!Patterns.matches(Patterns.SHA256_HEX, hash)) {
            f.addProblem("hash", "must be a lowercase hex SHA-256 of 64 characters");
        } else if (ok && !Sha256.hexOfUtf8(humanReadable).equals(hash)) {
            f.addProblem("hash", "does not match the SHA-256 of humanReadable");
        }
    }

    static Map<String, Object> view(ContractOffer o) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("contractNegotiationId", o.contractNegotiationId());
        v.put("humanReadable", o.humanReadable());
        v.put("hash", o.hash());
        v.put("status", o.status().name());
        v.put("createdDate", o.createdDate().toString());
        v.put("lastUpdatedDate", o.lastUpdatedDate().toString());
        return v;
    }

    private static String id(String value) {
        if (!Patterns.matches(Patterns.ID, value)) {
            throw ApiException.badRequest(
                    "contractNegotiationId", "does not match the pattern " + Patterns.ID.pattern());
        }
        return value;
    }

    private static int number(String name, String value, int min, int max) {
        try {
            int n = Integer.parseInt(value);
            if (n < min || n > max) {
                throw ApiException.badRequest(name, "must be between " + min + " and " + max);
            }
            return n;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(name, "must be an integer");
        }
    }
}
