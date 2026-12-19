package eu.simpl.contract.ui;

import static eu.simpl.contract.ui.UiConfig.BASE;

import eu.simpl.contract.common.json.JsonBody;
import eu.simpl.contract.common.text.Hashes;
import eu.simpl.contract.common.text.HtmlPolicy;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.Params;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/** The Contract UI backend operations (D9, D12, D14, D36 items 12 to 16, D54, D56). */
@RestController
public class OfferController {
    static final int ONE_MIB = 1024 * 1024;
    private final OfferService offers;
    private final ObjectMapper mapper;

    public OfferController(OfferService offers, ObjectMapper mapper) {
        this.offers = offers;
        this.mapper = mapper;
    }

    @PostMapping(BASE + "/contractOffers/{contractNegotiationId}")
    public ResponseEntity<Object> create(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) String raw) {
        String id = JsonBody.pathId("contractNegotiationId", contractNegotiationId);
        JsonBody b = JsonBody.parse(mapper, raw, true).allowOnly("humanReadable", "hash", "status");
        String hr = humanReadable(b);
        String hash = b.string("hash", true, JsonBody.HASH, 64, 64);
        String status = b.string("status", false, Pattern.compile("^CREATED$"), 1, 16);
        if (status == null && b.has("status") && b.errors().isEmpty()) {
            b.error("status", "Only CREATED is allowed.");
        }
        if (hr != null && hash != null && !Hashes.sha256(hr).equals(hash)) {
            b.error("hash", "Does not match the SHA-256 of humanReadable.");
        }
        b.validate();
        return Params.json(201, offers.create(id, hr, hash));
    }

    /** The humanReadable field, or null after recording its error (size in bytes, then the HTML policy). */
    private static String humanReadable(JsonBody b) {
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

    @GetMapping(BASE + "/contractOffers")
    public ResponseEntity<Object> list(HttpServletRequest rq) {
        Params.single(rq.getParameterMap());
        int page = Params.integer(rq.getParameter("page"), "page", 0, 0, Integer.MAX_VALUE / Params.MAX_SIZE);
        int size = Params.integer(rq.getParameter("size"), "size", 20, 1, Params.MAX_SIZE);
        return Params.json(200, offers.list(page, size));
    }

    @GetMapping(BASE + "/contractOffers/{contractNegotiationId}")
    public ResponseEntity<Object> get(@PathVariable String contractNegotiationId) {
        return Params.json(200, offers.get(JsonBody.pathId("contractNegotiationId", contractNegotiationId)));
    }

    @PatchMapping(BASE + "/contractOffers/{contractNegotiationId}/{operation}")
    public ResponseEntity<Object> decide(@PathVariable String contractNegotiationId, @PathVariable String operation) {
        String id = JsonBody.pathId("contractNegotiationId", contractNegotiationId);
        Offer.Status target = switch (operation) {
            case "ACCEPTED" -> Offer.Status.ACCEPTED;
            case "REJECTED" -> Offer.Status.REJECTED;
            default -> throw ApiException.badRequest("operation", "Must be ACCEPTED or REJECTED.");
        };
        return Params.json(200, offers.decide(id, target));
    }
}
