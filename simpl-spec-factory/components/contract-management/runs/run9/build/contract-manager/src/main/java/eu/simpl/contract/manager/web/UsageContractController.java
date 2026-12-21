package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.security.Caller;
import eu.simpl.contract.common.text.JsonFields;
import eu.simpl.contract.common.text.Patterns;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.RequestAttributes;
import eu.simpl.contract.manager.domain.LifecycleAction;
import eu.simpl.contract.manager.domain.LifecycleRules;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.ConsentLookup;
import eu.simpl.contract.manager.service.LifecycleService;
import eu.simpl.contract.manager.store.UsageContractFilter;
import eu.simpl.contract.manager.store.UsageContractStore;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** User-facing overview, details and lifecycle actions, and the inbound counter-party channel (D21 to D23, D44). */
@RestController
@RequestMapping("/contract/v1/usageContracts")
public class UsageContractController {

    static final Set<String> LIST_PARAMETERS = Set.of(
            "contractNegotiationId",
            "resourceName",
            "providerName",
            "lifecycleStatus",
            "processStatus",
            "page",
            "size");
    static final int REASON_MAX = 1000;

    private final UsageContractStore store;
    private final LifecycleService lifecycle;
    private final ConsentLookup consent;

    public UsageContractController(UsageContractStore store, LifecycleService lifecycle, ConsentLookup consent) {
        this.store = store;
        this.lifecycle = lifecycle;
        this.consent = consent;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam MultiValueMap<String, String> query, HttpServletRequest request) {
        Map<String, String> p = Paging.single(query, LIST_PARAMETERS);
        int page = Paging.page(p.get("page"));
        int size = Paging.size(p.get("size"));
        String id = p.get("contractNegotiationId");
        if (id != null && !Patterns.matches(Patterns.ID, id)) {
            throw ApiException.badRequest("contractNegotiationId", "does not match the pattern");
        }
        UsageContractFilter filter = new UsageContractFilter(
                id,
                text("resourceName", p.get("resourceName")),
                text("providerName", p.get("providerName")),
                enumValue("lifecycleStatus", LifecycleStatus.class, p.get("lifecycleStatus")),
                enumValue("processStatus", ProcessStatus.class, p.get("processStatus")));
        boolean canWrite = caller(request).canWrite();
        return Views.page(store.list(filter, page, size), c -> Views.usageContract(c, canWrite, null));
    }

    @GetMapping("/{contractNegotiationId}")
    public Map<String, Object> details(
            @PathVariable String contractNegotiationId,
            @RequestParam MultiValueMap<String, String> query,
            HttpServletRequest request) {
        String id = PathIds.negotiation(contractNegotiationId);
        Paging.single(query, Set.of());
        UsageContract record = store.find(id).orElseThrow(() -> ApiException.notFound("Usage contract not found"));
        ConsentLookup.ConsentAssertion assertion =
                record.side == Side.PROVIDER ? consent.find(id).orElse(null) : null;
        return Views.usageContract(record, caller(request).canWrite(), assertion);
    }

    @PostMapping("/{contractNegotiationId}/actions")
    public Map<String, Object> act(
            @PathVariable String contractNegotiationId,
            @RequestBody(required = false) JsonNode body,
            HttpServletRequest request) {
        String id = PathIds.negotiation(contractNegotiationId);
        JsonFields f = JsonFields.of(body).allowOnly(Set.of("action", "reason"));
        LifecycleAction action = f.enumValue("action", LifecycleAction.class, true);
        String reason = reason(f, action);
        f.done();
        UsageContract updated = lifecycle.act(id, action, reason);
        return Views.usageContract(updated, caller(request).canWrite(), null);
    }

    @PostMapping("/{contractNegotiationId}/lifecycleMessages")
    public Map<String, Object> receive(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) JsonNode body) {
        String id = PathIds.negotiation(contractNegotiationId);
        JsonFields f = JsonFields.of(body).allowOnly(Set.of("messageId", "action", "reason", "occurredAt", "senderId"));
        String messageId = f.required("messageId", Patterns.UUID);
        LifecycleAction action = f.enumValue("action", LifecycleAction.class, true);
        String reason = reason(f, action);
        String occurredAt = f.text("occurredAt", false);
        if (occurredAt != null) {
            try {
                java.time.OffsetDateTime.parse(occurredAt);
            } catch (java.time.format.DateTimeParseException e) {
                f.addProblem("occurredAt", "must be an RFC 3339 date-time");
            }
        }
        String senderId = f.required("senderId", Patterns.PARTICIPANT_ID);
        f.done();
        UsageContract updated = lifecycle.receive(id, UUID.fromString(messageId), action, reason, senderId);
        return Views.usageContract(updated, false, null);
    }

    static String reason(JsonFields f, LifecycleAction action) {
        boolean required = action != null && LifecycleRules.reasonRequired(action);
        String reason = f.text("reason", required, REASON_MAX);
        if (reason != null && reason.isBlank()) {
            f.addProblem("reason", "must not be blank");
            return null;
        }
        return reason;
    }

    private static Caller caller(HttpServletRequest request) {
        return (Caller) request.getAttribute(RequestAttributes.CALLER);
    }

    private static String text(String name, String value) {
        if (value != null && (value.isEmpty() || value.length() > 256)) {
            throw ApiException.badRequest(name, "must have 1 to 256 characters");
        }
        if (value != null && value.chars().anyMatch(Character::isISOControl)) {
            // the store cannot hold NUL and a filter never needs a control character
            throw ApiException.badRequest(name, "contains control characters");
        }
        return value;
    }

    private static <E extends Enum<E>> E enumValue(String name, Class<E> type, String value) {
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(name, "is not an allowed value");
        }
    }
}
