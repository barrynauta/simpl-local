package eu.europa.ec.simpl.onboarding.web;

import eu.europa.ec.simpl.onboarding.eidas.EidasCatalogue;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import eu.europa.ec.simpl.onboarding.persistence.RequestDocumentEntity;
import eu.europa.ec.simpl.onboarding.service.Paging;
import eu.europa.ec.simpl.onboarding.service.RequestService;
import eu.europa.ec.simpl.onboarding.service.WorkflowService;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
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

/** Onboarding requests, onboarding v1. */
@RestController
@RequestMapping("/v1/onboardingRequests")
public class RequestController {

    private final RequestService requests;
    private final WorkflowService workflow;
    private final EidasCatalogue catalogue;
    private final ApiMapper mapper;

    public RequestController(
            RequestService requests, WorkflowService workflow, EidasCatalogue catalogue, ApiMapper mapper) {
        this.requests = requests;
        this.workflow = workflow;
        this.catalogue = catalogue;
        this.mapper = mapper;
    }

    @GetMapping
    public Dtos.RequestPage search(Caller caller, @RequestParam MultiValueMap<String, String> params) {
        Map<String, String> filter = new HashMap<>();
        params.forEach((key, values) -> {
            String k = key;
            if (k.startsWith("filter.")) {
                k = k.substring("filter.".length());
            } else if (k.startsWith("filter[") && k.endsWith("]")) {
                k = k.substring("filter[".length(), k.length() - 1);
            }
            if (values != null && !values.isEmpty()) {
                filter.put(k, values.get(0));
            }
        });
        Page<OnboardingRequestEntity> page = requests.search(
                caller,
                filter,
                Paging.of(
                        params.getFirst("page"),
                        params.getFirst("size"),
                        params.get("sort"),
                        RequestService.SORT_FIELDS,
                        Sort.by(Sort.Direction.DESC, "creationTimestamp")));
        return new Dtos.RequestPage(
                page.getContent().stream().map(mapper::request).toList(),
                new Dtos.PageMetadata(page.getSize(), page.getNumber(), page.getTotalElements(), page.getTotalPages()),
                page.getContent().isEmpty());
    }

    @GetMapping("/{onboardingRequestId}")
    public Dtos.Request get(Caller caller, @PathVariable UUID onboardingRequestId) {
        return mapper.request(requests.get(onboardingRequestId, caller));
    }

    @PatchMapping("/{onboardingRequestId}")
    public Dtos.Request update(
            Caller caller,
            @PathVariable UUID onboardingRequestId,
            @RequestBody(required = false) Dtos.UpdateRequestInput body) {
        return mapper.request(requests.update(onboardingRequestId, caller, body));
    }

    @DeleteMapping("/{onboardingRequestId}")
    public ResponseEntity<Void> delete(Caller caller, @PathVariable UUID onboardingRequestId) {
        requests.delete(onboardingRequestId, caller);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{onboardingRequestId}/submit")
    public Dtos.Request submit(Caller caller, @PathVariable UUID onboardingRequestId) {
        return mapper.request(workflow.submit(onboardingRequestId, caller));
    }

    @PostMapping("/{onboardingRequestId}/requestRevision")
    public Dtos.Request requestRevision(Caller caller, @PathVariable UUID onboardingRequestId) {
        return mapper.request(workflow.requestRevision(onboardingRequestId, caller));
    }

    @PostMapping("/{onboardingRequestId}/reject")
    public Dtos.Request reject(
            Caller caller,
            @PathVariable UUID onboardingRequestId,
            @RequestBody(required = false) Dtos.RejectInput body) {
        return mapper.request(workflow.reject(onboardingRequestId, caller, body));
    }

    @PostMapping("/{onboardingRequestId}/approve")
    public Dtos.Request approve(Caller caller, @PathVariable UUID onboardingRequestId) {
        return mapper.request(workflow.approve(onboardingRequestId, caller));
    }

    @PostMapping("/{onboardingRequestId}/evaluateFaultRules")
    public ResponseEntity<Void> evaluateFaultRules(Caller caller, @PathVariable UUID onboardingRequestId) {
        workflow.evaluateFaultRules(onboardingRequestId, caller);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{onboardingRequestId}/comments")
    public Dtos.Request addComment(
            Caller caller,
            @PathVariable UUID onboardingRequestId,
            @RequestBody(required = false) Dtos.CommentInput body) {
        return mapper.request(requests.addComment(onboardingRequestId, caller, body));
    }

    @PostMapping("/{onboardingRequestId}/documents")
    public Dtos.Request requestAdditionalDocument(
            Caller caller,
            @PathVariable UUID onboardingRequestId,
            @RequestBody(required = false) Dtos.AdditionalDocumentInput body) {
        return mapper.request(requests.requestAdditionalDocument(onboardingRequestId, caller, body));
    }

    @PatchMapping("/{onboardingRequestId}/documents")
    public Dtos.Request uploadDocument(
            Caller caller,
            @PathVariable UUID onboardingRequestId,
            @RequestBody(required = false) Dtos.UploadInput body) {
        return mapper.request(requests.upload(onboardingRequestId, caller, body));
    }

    @GetMapping("/{onboardingRequestId}/documents/{documentId}")
    public Dtos.Document getDocument(
            Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        RequestDocumentEntity d = requests.getDocument(onboardingRequestId, documentId, caller);
        return mapper.document(d.getRequest(), d, true);
    }

    @DeleteMapping("/{onboardingRequestId}/documents/{documentId}")
    public ResponseEntity<Void> deleteDocument(
            Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        requests.deleteDocument(onboardingRequestId, documentId, caller);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{onboardingRequestId}/documents/{documentId}/eidasAttributes")
    public List<Dtos.EidasAttributeWithValue> eidasAttributes(
            Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        Map<UUID, String> values = requests.eidasValues(onboardingRequestId, documentId, caller);
        return catalogue.all().stream()
                .filter(a -> values.containsKey(a.id()))
                .map(a -> new Dtos.EidasAttributeWithValue(
                        a.id(),
                        a.uri(),
                        a.friendlyName(),
                        a.humanReadableName(),
                        a.category(),
                        a.personType().name(),
                        values.get(a.id())))
                .toList();
    }

    @PostMapping("/{onboardingRequestId}/documents/{documentId}/eidasAttributes")
    public ResponseEntity<Void> fetchEidasAttributes(
            Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        requests.fetchEidas(onboardingRequestId, documentId, caller);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{onboardingRequestId}/identityAttributes")
    public List<Dtos.IdentityAttribute> identityAttributes(Caller caller, @PathVariable UUID onboardingRequestId) {
        return mapper.identityAttributes(requests.identityAttributes(onboardingRequestId, caller));
    }

    @PutMapping("/{onboardingRequestId}/identityAttributes")
    public ResponseEntity<Void> replaceIdentityAttributes(
            Caller caller,
            @PathVariable UUID onboardingRequestId,
            @RequestBody(required = false) List<Dtos.IdentityAttribute> body) {
        requests.replaceIdentityAttributes(onboardingRequestId, caller, body);
        return ResponseEntity.noContent().build();
    }
}
