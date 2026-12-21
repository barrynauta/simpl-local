package eu.simpl.contract.manager.api;

import static eu.simpl.contract.manager.config.ManagerConfiguration.BASE;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Caller;
import eu.simpl.contract.common.ContentRules;
import eu.simpl.contract.common.JsonBody;
import eu.simpl.contract.common.Patterns;
import eu.simpl.contract.common.Times;
import eu.simpl.contract.manager.domain.LifecycleAction;
import eu.simpl.contract.manager.domain.LifecycleRules;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.ConsentReader;
import eu.simpl.contract.manager.service.LifecycleMessage;
import eu.simpl.contract.manager.service.LifecycleService;
import eu.simpl.contract.manager.store.ListFilter;
import eu.simpl.contract.manager.store.Page;
import eu.simpl.contract.manager.store.UsageContractRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** User-facing overview, details and lifecycle actions (D21, D22, D23), and the inbound counter-party channel (D44). */
@RestController
@RequestMapping(BASE + "/usageContracts")
public class UsageContractController {

    private static final int REASON_MAX = 1000;

    private final UsageContractRepository contracts;
    private final LifecycleService lifecycle;
    private final ConsentReader consent;

    public UsageContractController(
            UsageContractRepository contracts, LifecycleService lifecycle, ConsentReader consent) {
        this.contracts = contracts;
        this.lifecycle = lifecycle;
        this.consent = consent;
    }

    @GetMapping
    public Map<String, Object> list(
            @RequestParam(required = false) String contractNegotiationId,
            @RequestParam(required = false) String resourceName,
            @RequestParam(required = false) String providerName,
            @RequestParam(required = false) String lifecycleStatus,
            @RequestParam(required = false) String processStatus,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size,
            HttpServletRequest request) {
        int pageNumber = Requests.page(page);
        int pageSize = Requests.size(size);
        if (contractNegotiationId != null) {
            Requests.negotiationId(contractNegotiationId);
        }
        checkName("resourceName", resourceName);
        checkName("providerName", providerName);
        ListFilter filter = new ListFilter(
                contractNegotiationId,
                resourceName,
                providerName,
                Requests.enumValue(LifecycleStatus.class, "lifecycleStatus", lifecycleStatus),
                Requests.enumValue(ProcessStatus.class, "processStatus", processStatus));
        Caller caller = Caller.of(request);
        Page<UsageContract> result = contracts.list(filter, pageNumber, pageSize);
        List<Map<String, Object>> items = result.items().stream()
                .map(c -> Views.usageContract(c, caller, null))
                .toList();
        return Views.page(items, pageNumber, pageSize, result.totalItems());
    }

    private static void checkName(String field, String value) {
        if (value != null && (value.isEmpty() || value.length() > Requests.NAME_MAX)) {
            throw ApiException.badRequest(field, "Must be 1 to 256 characters");
        }
        if (value != null && ContentRules.hasControlCharacters(value)) {
            throw ApiException.badRequest(field, "Must not contain control characters");
        }
    }

    @GetMapping("/{contractNegotiationId}")
    public Map<String, Object> details(@PathVariable String contractNegotiationId, HttpServletRequest request) {
        String id = Requests.negotiationId(contractNegotiationId);
        UsageContract record = find(id);
        Map<String, String> assertion =
                record.side == Side.PROVIDER ? consent.find(id).orElse(null) : null;
        return Views.usageContract(record, Caller.of(request), assertion);
    }

    @PostMapping("/{contractNegotiationId}/actions")
    public Map<String, Object> act(
            @PathVariable String contractNegotiationId,
            @RequestBody(required = false) JsonNode json,
            HttpServletRequest request) {
        String id = Requests.negotiationId(contractNegotiationId);
        JsonBody body = JsonBody.of(json).allowOnly("action", "reason");
        LifecycleAction action = action(body);
        String reason = body.text("reason", REASON_MAX, action != null && LifecycleRules.reasonRequired(action));
        body.validate();
        find(id);
        UsageContract record = lifecycle.act(id, action, reason);
        return Views.usageContract(record, Caller.of(request), null);
    }

    @PostMapping("/{contractNegotiationId}/lifecycleMessages")
    public Map<String, Object> receive(
            @PathVariable String contractNegotiationId,
            @RequestBody(required = false) JsonNode json,
            HttpServletRequest request) {
        String id = Requests.negotiationId(contractNegotiationId);
        JsonBody body = JsonBody.of(json).allowOnly("messageId", "action", "reason", "occurredAt", "senderId");
        String messageId = body.requiredString("messageId", Patterns.UUID);
        LifecycleAction action = action(body);
        String reason = body.text("reason", REASON_MAX, action != null && LifecycleRules.reasonRequired(action));
        String occurredAt = body.optionalString("occurredAt", null);
        if (occurredAt != null && Times.parse(occurredAt).isEmpty()) {
            body.error("occurredAt", "Must be an RFC 3339 date-time");
        }
        String senderId = body.requiredString("senderId", Patterns.PARTICIPANT_ID);
        body.validate();
        find(id);
        UsageContract record =
                lifecycle.receive(id, new LifecycleMessage(UUID.fromString(messageId), action, reason, senderId));
        return Views.usageContract(record, Caller.of(request), null);
    }

    private static LifecycleAction action(JsonBody body) {
        String text = body.requiredString(
                "action",
                Pattern.compile(
                        "^(REQUEST_REVOCATION|ACCEPT_REVOCATION|REJECT_REVOCATION|SUSPEND|REQUEST_REACTIVATION|REACTIVATE|TERMINATE)$"));
        return text == null ? null : LifecycleAction.valueOf(text);
    }

    private UsageContract find(String id) {
        return contracts
                .find(id)
                .orElseThrow(() -> ApiException.notFound("No usage contract for this contractNegotiationId"));
    }
}
