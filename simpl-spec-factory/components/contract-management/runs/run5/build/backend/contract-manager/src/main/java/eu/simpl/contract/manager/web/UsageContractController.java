package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Caller;
import eu.simpl.contract.common.FieldViolation;
import eu.simpl.contract.common.OperationSpec;
import eu.simpl.contract.common.PageResponse;
import eu.simpl.contract.common.Paging;
import eu.simpl.contract.common.TextRules;
import eu.simpl.contract.manager.config.CmConfig;
import eu.simpl.contract.manager.domain.LifecycleAction;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.persistence.UsageContractFilter;
import eu.simpl.contract.manager.service.ClauseDocumentService;
import eu.simpl.contract.manager.service.LifecycleService;
import eu.simpl.contract.manager.service.QueryService;
import eu.simpl.contract.manager.service.Requests;
import eu.simpl.contract.manager.service.Views;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;

/** User-facing operations with a Keycloak token (D21, D22, D25, D26), plus the inbound lifecycle channel (D44). */
@RestController
@RequestMapping("/contract/v1")
public class UsageContractController {

    static final Set<String> LIST_PARAMS = Set.of(
            "contractNegotiationId",
            "resourceName",
            "providerName",
            "lifecycleStatus",
            "processStatus",
            "page",
            "size");

    private final QueryService queries;
    private final LifecycleService lifecycle;
    private final ClauseDocumentService documents;
    private final ObjectMapper mapper;

    public UsageContractController(
            QueryService queries, LifecycleService lifecycle, ClauseDocumentService documents, ObjectMapper mapper) {
        this.queries = queries;
        this.lifecycle = lifecycle;
        this.documents = documents;
        this.mapper = mapper;
    }

    @GetMapping("/usageContracts")
    @OperationSpec
    public PageResponse<Map<String, Object>> list(HttpServletRequest request) {
        Map<String, String[]> params = request.getParameterMap();
        Paging paging = Paging.from(params, LIST_PARAMS);
        UsageContractFilter filter = filter(params);
        Caller.requireRead();
        return queries.list(filter, paging, Caller.canWrite());
    }

    static UsageContractFilter filter(Map<String, String[]> params) {
        List<FieldViolation> violations = new ArrayList<>();
        String id = Paging.single(params, "contractNegotiationId");
        if (id != null && !TextRules.ID.matcher(id).matches()) {
            violations.add(new FieldViolation("contractNegotiationId", "does not match " + TextRules.ID.pattern()));
        }
        String resource = text(params, "resourceName", violations);
        String provider = text(params, "providerName", violations);
        LifecycleStatus lifecycleStatus = value(params, "lifecycleStatus", LifecycleStatus.class, violations);
        ProcessStatus processStatus = value(params, "processStatus", ProcessStatus.class, violations);
        if (!violations.isEmpty()) {
            throw ApiException.badRequest(violations);
        }
        return new UsageContractFilter(id, resource, provider, lifecycleStatus, processStatus);
    }

    static String text(Map<String, String[]> params, String name, List<FieldViolation> violations) {
        String value = Paging.single(params, name);
        if (value != null && (value.length() > TextRules.NAME_MAX || TextRules.plainTextProblem(value) != null)) {
            violations.add(new FieldViolation(name, "must be 1 to 256 characters of plain text"));
            return null;
        }
        return value;
    }

    static <E extends Enum<E>> E value(
            Map<String, String[]> params, String name, Class<E> type, List<FieldViolation> violations) {
        String value = Paging.single(params, name);
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            violations.add(new FieldViolation(name, "is not an allowed value"));
            return null;
        }
    }

    @GetMapping("/usageContracts/{contractNegotiationId}")
    @OperationSpec
    public Map<String, Object> details(HttpServletRequest request, @PathVariable String contractNegotiationId) {
        Inputs.path("contractNegotiationId", contractNegotiationId, TextRules.ID);
        Paging.from(request.getParameterMap(), Set.of());
        Caller.requireRead();
        return queries.details(contractNegotiationId, Caller.canWrite());
    }

    @PostMapping("/usageContracts/{contractNegotiationId}/actions")
    @OperationSpec(body = OperationSpec.Body.JSON_REQUIRED)
    public Map<String, Object> act(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) byte[] body) {
        Inputs.path("contractNegotiationId", contractNegotiationId, TextRules.ID);
        Object[] input = Inputs.action(mapper, body);
        Caller.requireWrite();
        UsageContract record = lifecycle.act(contractNegotiationId, (LifecycleAction) input[0], (String) input[1]);
        return Views.usageContract(record, null, record.availableActions(true, false));
    }

    @PostMapping("/usageContracts/{contractNegotiationId}/lifecycleMessages")
    @OperationSpec(body = OperationSpec.Body.JSON_REQUIRED)
    public Map<String, Object> receive(
            @PathVariable String contractNegotiationId, @RequestBody(required = false) byte[] body) {
        Inputs.path("contractNegotiationId", contractNegotiationId, TextRules.ID);
        Requests.LifecycleMessage message = Inputs.message(mapper, body);
        Caller.requireKey(CmConfig.CONNECTOR);
        UsageContract record = lifecycle.receive(contractNegotiationId, message);
        return Views.usageContract(record, null, List.of());
    }

    @PostMapping("/contractClauseDocuments")
    @ResponseStatus(HttpStatus.CREATED)
    @OperationSpec(body = OperationSpec.Body.MULTIPART)
    public Map<String, Object> upload(@RequestParam(name = "file", required = false) MultipartFile file)
            throws IOException {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("file", "is required and must not be empty");
        }
        String name = file.getOriginalFilename();
        if (name == null
                || name.isBlank()
                || name.length() > TextRules.NAME_MAX
                || TextRules.plainTextProblem(name) != null) {
            throw ApiException.badRequest("file", "needs a file name of 1 to 256 characters");
        }
        byte[] content = file.getBytes();
        String mediaType = documents.mediaType(content, name, file.getContentType());
        Caller.requireWrite();
        return documents.store(name, mediaType, content);
    }
}
