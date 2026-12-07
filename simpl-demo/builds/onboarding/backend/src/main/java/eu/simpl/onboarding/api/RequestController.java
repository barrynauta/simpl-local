package eu.simpl.onboarding.api;

import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.service.Obj;
import eu.simpl.onboarding.service.RequestService;
import eu.simpl.onboarding.service.WorkflowService;
import eu.simpl.onboarding.store.RequestStore.SearchFilter;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.JsonBody;
import eu.simpl.onboarding.web.Params;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Onboarding requests (v1). */
@RestController
public class RequestController {

    private static final String REQUEST = "/v1/onboardingRequests/{requestId}";
    private static final String DOCUMENT = REQUEST + "/documents/{documentId}";

    private final RequestService requests;
    private final WorkflowService workflow;

    public RequestController(RequestService requests, WorkflowService workflow) {
        this.requests = requests;
        this.workflow = workflow;
    }

    private static UUID rid(String value) {
        return Params.id(value, "onboardingRequestId");
    }

    private static UUID did(String value) {
        return Params.id(value, "documentId");
    }

    @GetMapping("/v1/onboardingRequests")
    public Obj search(HttpServletRequest request) {
        Params.Page page = Params.page(
                request.getParameter("page"),
                request.getParameter("size"),
                ManagementController.values(request, "sort"),
                RequestService.SORT,
                "creationTimestamp,ASC");
        return requests.search(Caller.current(), page, filter(request));
    }

    static SearchFilter filter(HttpServletRequest request) {
        String status = text(request, "status", 100);
        RequestStatus parsed = null;
        if (status != null) {
            try {
                parsed = RequestStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
                throw ApiException.invalid("Query parameter status has an invalid value");
            }
        }
        return new SearchFilter(
                null,
                parsed,
                text(request, "organization", 255),
                text(request, "email", 255),
                time(request, "creationTimestampFrom"),
                time(request, "creationTimestampTo"),
                time(request, "updateTimestampFrom"),
                time(request, "updateTimestampTo"),
                time(request, "lastStatusUpdateTimestampFrom"),
                time(request, "lastStatusUpdateTimestampTo"));
    }

    private static String text(HttpServletRequest request, String name, int max) {
        String value = request.getParameter(name);
        if (value == null) {
            return null;
        }
        if (value.length() > max) {
            throw ApiException.invalid("Query parameter " + name + " must have at most " + max + " characters");
        }
        if (value.indexOf('\0') >= 0) {
            throw ApiException.invalid("Query parameter " + name + " is malformed");
        }
        return value;
    }

    private static Instant time(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null
                ? null
                : JsonBody.parseDateTime(value, "Query parameter " + name).toInstant();
    }

    @GetMapping(REQUEST)
    public Obj get(@PathVariable String requestId) {
        return requests.get(Caller.current(), rid(requestId));
    }

    @PatchMapping(REQUEST)
    public Obj update(@PathVariable String requestId, @RequestBody(required = false) byte[] body) {
        return requests.update(Caller.current(), rid(requestId), body);
    }

    @DeleteMapping(REQUEST)
    public ResponseEntity<Void> delete(@PathVariable String requestId) {
        requests.delete(Caller.current(), rid(requestId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping(REQUEST + "/submit")
    public Obj submit(@PathVariable String requestId) {
        return workflow.submit(Caller.current(), rid(requestId));
    }

    @PostMapping(REQUEST + "/requestRevision")
    public Obj requestRevision(@PathVariable String requestId) {
        return workflow.requestRevision(Caller.current(), rid(requestId));
    }

    @PostMapping(REQUEST + "/reject")
    public Obj reject(@PathVariable String requestId, @RequestBody(required = false) byte[] body) {
        UUID id = rid(requestId);
        return workflow.reject(Caller.current(), id, body);
    }

    @PostMapping(REQUEST + "/approve")
    public Obj approve(@PathVariable String requestId) {
        return workflow.approve(Caller.current(), rid(requestId));
    }

    @PostMapping(REQUEST + "/evaluateFaultRules")
    public ResponseEntity<Void> evaluateFaultRules(@PathVariable String requestId) {
        workflow.evaluateFaultRules(Caller.current(), rid(requestId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping(REQUEST + "/documents")
    public Obj requestAdditionalDocument(@PathVariable String requestId, @RequestBody(required = false) byte[] body) {
        UUID id = rid(requestId);
        return requests.requestAdditionalDocument(Caller.current(), id, body);
    }

    @PatchMapping(REQUEST + "/documents")
    public Obj uploadDocument(@PathVariable String requestId, @RequestBody(required = false) byte[] body) {
        UUID id = rid(requestId);
        return requests.uploadDocument(Caller.current(), id, body);
    }

    @GetMapping(DOCUMENT)
    public Obj getDocument(@PathVariable String requestId, @PathVariable String documentId) {
        return requests.getDocument(Caller.current(), rid(requestId), did(documentId));
    }

    @DeleteMapping(DOCUMENT)
    public ResponseEntity<Void> deleteDocument(@PathVariable String requestId, @PathVariable String documentId) {
        requests.deleteDocument(Caller.current(), rid(requestId), did(documentId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping(DOCUMENT + "/eidasAttributes")
    public List<Obj> eidasAttributes(@PathVariable String requestId, @PathVariable String documentId) {
        return requests.eidasAttributes(Caller.current(), rid(requestId), did(documentId));
    }

    @PostMapping(DOCUMENT + "/eidasAttributes")
    public ResponseEntity<Void> fetchEidasAttributes(@PathVariable String requestId, @PathVariable String documentId) {
        requests.fetchEidasAttributes(Caller.current(), rid(requestId), did(documentId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping(REQUEST + "/identityAttributes")
    public List<Obj> identityAttributes(@PathVariable String requestId) {
        return requests.identityAttributes(rid(requestId));
    }

    @PutMapping(REQUEST + "/identityAttributes")
    public ResponseEntity<Void> replaceIdentityAttributes(
            @PathVariable String requestId, @RequestBody(required = false) byte[] body) {
        requests.replaceIdentityAttributes(Caller.current(), rid(requestId), body);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(REQUEST + "/comments")
    public Obj addComment(@PathVariable String requestId, @RequestBody(required = false) byte[] body) {
        UUID id = rid(requestId);
        return requests.addComment(Caller.current(), id, body);
    }
}
