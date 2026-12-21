package eu.simpl.contract.manager.web;

import static eu.simpl.contract.manager.config.ManagerConfig.BASE;

import eu.simpl.contract.common.json.JsonBody;
import eu.simpl.contract.common.security.Caller;
import eu.simpl.contract.common.web.Params;
import eu.simpl.contract.manager.domain.Enums.LifecycleAction;
import eu.simpl.contract.manager.domain.Enums.LifecycleStatus;
import eu.simpl.contract.manager.domain.Enums.ProcessStatus;
import eu.simpl.contract.manager.service.LifecycleService;
import eu.simpl.contract.manager.service.QueryService;
import eu.simpl.contract.manager.store.ContractStore.ListFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/** The user-facing usage contract operations (D21, D22) and the inbound counter-party channel (D22, D44). */
@RestController
public class UsageContractController {
    private final QueryService query;
    private final LifecycleService lifecycle;
    private final ObjectMapper mapper;

    public UsageContractController(QueryService query, LifecycleService lifecycle, ObjectMapper mapper) {
        this.query = query;
        this.lifecycle = lifecycle;
        this.mapper = mapper;
    }

    @GetMapping(BASE + "/usageContracts")
    public ResponseEntity<Object> list(HttpServletRequest rq) {
        Params.single(rq.getParameterMap());
        String id = rq.getParameter("contractNegotiationId");
        if (id != null) {
            JsonBody.pathId("contractNegotiationId", id);
        }
        ListFilter f = new ListFilter(
                id,
                Params.text(rq.getParameter("resourceName"), "resourceName", 256),
                Params.text(rq.getParameter("providerName"), "providerName", 256),
                Params.enumValue(rq.getParameter("lifecycleStatus"), "lifecycleStatus", LifecycleStatus.class),
                Params.enumValue(rq.getParameter("processStatus"), "processStatus", ProcessStatus.class));
        int page = Params.integer(rq.getParameter("page"), "page", 0, 0, Integer.MAX_VALUE / Params.MAX_SIZE);
        int size = Params.integer(rq.getParameter("size"), "size", 20, 1, Params.MAX_SIZE);
        return Params.json(200, query.list(f, page, size, Caller.of(rq).canWrite()));
    }

    @GetMapping(BASE + "/usageContracts/{contractNegotiationId}")
    public ResponseEntity<Object> details(@PathVariable String contractNegotiationId, HttpServletRequest rq) {
        String id = JsonBody.pathId("contractNegotiationId", contractNegotiationId);
        return Params.json(200, query.details(id, Caller.of(rq).canWrite()));
    }

    @PostMapping(BASE + "/usageContracts/{contractNegotiationId}/actions")
    public ResponseEntity<Object> act(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) String raw) {
        String id = JsonBody.pathId("contractNegotiationId", contractNegotiationId);
        JsonBody b = JsonBody.parse(mapper, raw, true).allowOnly("action", "reason");
        LifecycleAction action = b.enumValue("action", true, LifecycleAction.class);
        String reason = reason(b, action);
        b.validate();
        return Params.json(200, lifecycle.act(id, action, reason));
    }

    @PostMapping(BASE + "/usageContracts/{contractNegotiationId}/lifecycleMessages")
    public ResponseEntity<Object> receive(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) String raw) {
        String id = JsonBody.pathId("contractNegotiationId", contractNegotiationId);
        JsonBody b =
                JsonBody.parse(mapper, raw, true).allowOnly("messageId", "action", "reason", "occurredAt", "senderId");
        String messageId = b.uuid("messageId", true);
        LifecycleAction action = b.enumValue("action", true, LifecycleAction.class);
        String reason = reason(b, action);
        var occurredAt = b.dateTime("occurredAt", false);
        String senderId = b.participant("senderId", true);
        b.validate();
        return Params.json(
                200,
                lifecycle.receive(id, new LifecycleService.Message(messageId, action, reason, occurredAt, senderId)));
    }

    /** Reason: required for five actions, 1 to 1000 characters, plain text (D22, D30, D31). */
    static String reason(JsonBody b, LifecycleAction action) {
        boolean required = action != null && action.reasonRequired();
        return b.text("reason", required, 1, 1000);
    }
}
