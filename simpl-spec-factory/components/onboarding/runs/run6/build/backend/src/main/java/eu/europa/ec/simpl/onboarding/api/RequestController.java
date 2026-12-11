package eu.europa.ec.simpl.onboarding.api;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.DocumentDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.EidasAttributeWithValueDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.IdentityAttributeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RequestDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RequestPageDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.UserOnboardingDataDto;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.AdditionalDocumentBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.CommentBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.IdentityAttributeBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.RejectBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.UpdateRequestBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.UploadBody;
import eu.europa.ec.simpl.onboarding.security.Caller;
import eu.europa.ec.simpl.onboarding.service.RequestService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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

/** Onboarding requests (onboarding v1). */
@RestController
@RequestMapping("/v1")
public class RequestController {

    static final List<String> FILTERS = List.of(
            "email",
            "organization",
            "status",
            "creationTimestampFrom",
            "creationTimestampTo",
            "updateTimestampFrom",
            "updateTimestampTo",
            "lastStatusUpdateTimestampFrom",
            "lastStatusUpdateTimestampTo");

    private final RequestService service;

    public RequestController(RequestService service) {
        this.service = service;
    }

    @GetMapping("/onboardingRequests")
    public RequestPageDto search(
            Caller caller,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            HttpServletRequest request) {
        return service.search(caller, page, size, request.getParameterValues("sort"), filters(request));
    }

    /** Reads the exploded filter object: email=..., also filter.email=... and filter[email]=... . */
    static Map<String, String> filters(HttpServletRequest request) {
        Map<String, String> out = new HashMap<>();
        for (String name : FILTERS) {
            String v = first(request, name);
            if (v == null) {
                v = first(request, "filter." + name);
            }
            if (v == null) {
                v = first(request, "filter[" + name + "]");
            }
            if (v != null) {
                out.put(name, v);
            }
        }
        return out;
    }

    private static String first(HttpServletRequest request, String name) {
        String[] v = request.getParameterValues(name);
        return v == null || v.length == 0 ? null : v[0];
    }

    @GetMapping("/onboardingRequests/{onboardingRequestId}")
    public RequestDto get(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.get(caller, onboardingRequestId);
    }

    @PatchMapping("/onboardingRequests/{onboardingRequestId}")
    public RequestDto update(
            Caller caller, @PathVariable UUID onboardingRequestId, @RequestBody UpdateRequestBody body) {
        return service.update(caller, onboardingRequestId, body);
    }

    @DeleteMapping("/onboardingRequests/{onboardingRequestId}")
    public ResponseEntity<Void> delete(Caller caller, @PathVariable UUID onboardingRequestId) {
        service.delete(caller, onboardingRequestId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/submit")
    public RequestDto submit(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.submit(caller, onboardingRequestId);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/approve")
    public RequestDto approve(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.approve(caller, onboardingRequestId);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/reject")
    public RequestDto reject(Caller caller, @PathVariable UUID onboardingRequestId, @RequestBody RejectBody body) {
        return service.reject(caller, onboardingRequestId, body);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/requestRevision")
    public RequestDto requestRevision(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.requestRevision(caller, onboardingRequestId);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/evaluateFaultRules")
    public ResponseEntity<Void> evaluateFaultRules(Caller caller, @PathVariable UUID onboardingRequestId) {
        service.evaluateFaultRules(caller, onboardingRequestId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/comments")
    public RequestDto addComment(Caller caller, @PathVariable UUID onboardingRequestId, @RequestBody CommentBody body) {
        return service.addComment(caller, onboardingRequestId, body);
    }

    @PatchMapping("/onboardingRequests/{onboardingRequestId}/documents")
    public RequestDto upload(Caller caller, @PathVariable UUID onboardingRequestId, @RequestBody UploadBody body) {
        return service.upload(caller, onboardingRequestId, body);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/documents")
    public RequestDto requestAdditionalDocument(
            Caller caller, @PathVariable UUID onboardingRequestId, @RequestBody AdditionalDocumentBody body) {
        return service.requestAdditionalDocument(caller, onboardingRequestId, body);
    }

    @GetMapping("/onboardingRequests/{onboardingRequestId}/documents/{documentId}")
    public DocumentDto document(Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        return service.document(caller, onboardingRequestId, documentId);
    }

    @DeleteMapping("/onboardingRequests/{onboardingRequestId}/documents/{documentId}")
    public ResponseEntity<Void> deleteDocument(
            Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        service.deleteDocument(caller, onboardingRequestId, documentId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes")
    public List<EidasAttributeWithValueDto> eidasAttributes(
            Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        return service.eidasAttributes(caller, onboardingRequestId, documentId);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes")
    public ResponseEntity<Void> fetchEidas(
            Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        service.fetchEidas(caller, onboardingRequestId, documentId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/onboardingRequests/{onboardingRequestId}/identityAttributes")
    public List<IdentityAttributeDto> identityAttributes(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.identityAttributes(caller, onboardingRequestId);
    }

    @PutMapping("/onboardingRequests/{onboardingRequestId}/identityAttributes")
    public ResponseEntity<Void> setIdentityAttributes(
            Caller caller, @PathVariable UUID onboardingRequestId, @RequestBody List<IdentityAttributeBody> body) {
        service.setIdentityAttributes(caller, onboardingRequestId, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/onboardingData")
    public UserOnboardingDataDto onboardingData(Caller caller) {
        return service.onboardingData(caller);
    }
}
