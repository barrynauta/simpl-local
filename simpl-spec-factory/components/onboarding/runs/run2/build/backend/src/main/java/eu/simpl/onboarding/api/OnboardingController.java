package eu.simpl.onboarding.api;

import eu.simpl.onboarding.api.Dtos.DocumentDto;
import eu.simpl.onboarding.api.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.api.Dtos.RequestPageDto;
import eu.simpl.onboarding.service.ApprovalService;
import eu.simpl.onboarding.service.DocumentService;
import eu.simpl.onboarding.service.LifecycleService;
import eu.simpl.onboarding.service.RequestService;
import eu.simpl.onboarding.web.Caller;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Onboarding request operations of onboarding v1. Roles are enforced by the route table (ApiRoutes, D26). */
@RestController
@RequestMapping(path = "/v1/onboardingRequests", produces = MediaType.APPLICATION_JSON_VALUE)
public class OnboardingController {

    private final RequestService requests;
    private final DocumentService documents;
    private final LifecycleService lifecycle;
    private final ApprovalService approval;

    public OnboardingController(RequestService requests, DocumentService documents, LifecycleService lifecycle,
                                ApprovalService approval) {
        this.requests = requests;
        this.documents = documents;
        this.lifecycle = lifecycle;
        this.approval = approval;
    }

    @GetMapping
    public RequestPageDto search(@RequestParam Map<String, String> query,
                                 @RequestParam(name = "sort", required = false) String[] sort) {
        return requests.search(query, sort, Caller.current());
    }

    @GetMapping("/{id}")
    public RequestDto get(@PathVariable String id) {
        return requests.get(id, Caller.current());
    }

    @PatchMapping("/{id}")
    public RequestDto patch(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        return requests.patch(id, body, Caller.current());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        requests.delete(id, Caller.current());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/submit")
    public RequestDto submit(@PathVariable String id) {
        return lifecycle.submit(id, Caller.current());
    }

    @PostMapping("/{id}/requestRevision")
    public RequestDto requestRevision(@PathVariable String id) {
        return lifecycle.requestRevision(id, Caller.current());
    }

    @PostMapping("/{id}/reject")
    public RequestDto reject(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        return lifecycle.reject(id, body, Caller.current());
    }

    @PostMapping("/{id}/approve")
    public RequestDto approve(@PathVariable String id) {
        return approval.approve(id, Caller.current());
    }

    @PostMapping("/{id}/evaluateFaultRules")
    public ResponseEntity<Void> evaluateFaultRules(@PathVariable String id) {
        lifecycle.evaluateFaultRules(id, Caller.current());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/comments")
    public RequestDto addComment(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        return requests.addComment(id, body, Caller.current());
    }

    @PostMapping("/{id}/documents")
    public RequestDto requestAdditionalDocument(@PathVariable String id,
                                                @RequestBody(required = false) JsonNode body) {
        return documents.requestAdditional(id, body, Caller.current());
    }

    @PatchMapping("/{id}/documents")
    public RequestDto uploadDocument(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        return documents.upload(id, body, Caller.current());
    }

    @GetMapping("/{id}/documents/{documentId}")
    public DocumentDto getDocument(@PathVariable String id, @PathVariable String documentId) {
        return documents.get(id, documentId, Caller.current());
    }

    @DeleteMapping("/{id}/documents/{documentId}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String id, @PathVariable String documentId) {
        documents.deleteContent(id, documentId, Caller.current());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/documents/{documentId}/eidasAttributes")
    public List<EidasAttributeDto> eidasAttributes(@PathVariable String id, @PathVariable String documentId) {
        return documents.eidasAttributes(id, documentId, Caller.current());
    }

    @PostMapping("/{id}/documents/{documentId}/eidasAttributes")
    public ResponseEntity<Void> fetchEidas(@PathVariable String id, @PathVariable String documentId) {
        documents.fetchEidas(id, documentId, Caller.current());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/identityAttributes")
    public List<IdentityAttributeDto> identityAttributes(@PathVariable String id) {
        return requests.identityAttributes(id, Caller.current());
    }

    @PutMapping("/{id}/identityAttributes")
    public ResponseEntity<Void> replaceIdentityAttributes(@PathVariable String id,
                                                          @RequestBody(required = false) JsonNode body) {
        requests.replaceIdentityAttributes(id, body, Caller.current());
        return ResponseEntity.noContent().build();
    }
}
