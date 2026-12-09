package eu.simpl.onboarding.web;

import eu.simpl.onboarding.service.RequestService;
import eu.simpl.onboarding.web.Dtos.AdditionalDocumentInput;
import eu.simpl.onboarding.web.Dtos.CommentInput;
import eu.simpl.onboarding.web.Dtos.DocumentDto;
import eu.simpl.onboarding.web.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeInput;
import eu.simpl.onboarding.web.Dtos.RejectInput;
import eu.simpl.onboarding.web.Dtos.RequestDto;
import eu.simpl.onboarding.web.Dtos.RequestPage;
import eu.simpl.onboarding.web.Dtos.UpdateRequestInput;
import eu.simpl.onboarding.web.Dtos.UploadInput;
import eu.simpl.onboarding.web.Dtos.UserOnboardingDataDto;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Onboarding requests (onboarding v1). */
@RestController
@RequestMapping(path = "/v1", produces = {"application/json", "application/problem+json"})
public class RequestController {

    private final RequestService service;

    public RequestController(RequestService service) {
        this.service = service;
    }

    @GetMapping("/onboardingRequests")
    public RequestPage search(Caller caller,
                              @RequestParam(required = false) Integer page,
                              @RequestParam(required = false) Integer size,
                              @RequestParam(required = false) List<String> sort,
                              @RequestParam(required = false) String status,
                              @RequestParam(required = false) String organization,
                              @RequestParam(required = false) String email,
                              @RequestParam(required = false) String creationTimestampFrom,
                              @RequestParam(required = false) String creationTimestampTo,
                              @RequestParam(required = false) String updateTimestampFrom,
                              @RequestParam(required = false) String updateTimestampTo,
                              @RequestParam(required = false) String lastStatusUpdateTimestampFrom,
                              @RequestParam(required = false) String lastStatusUpdateTimestampTo) {
        return service.search(caller, page, size, sort, new RequestService.Filter(status, organization, email,
                creationTimestampFrom, creationTimestampTo, updateTimestampFrom, updateTimestampTo,
                lastStatusUpdateTimestampFrom, lastStatusUpdateTimestampTo));
    }

    @GetMapping("/onboardingRequests/{onboardingRequestId}")
    public RequestDto get(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.get(onboardingRequestId, caller);
    }

    @PatchMapping(path = "/onboardingRequests/{onboardingRequestId}", consumes = "application/json")
    public RequestDto update(Caller caller, @PathVariable UUID onboardingRequestId,
                             @RequestBody(required = false) UpdateRequestInput in) {
        return service.update(onboardingRequestId, in, caller);
    }

    @DeleteMapping("/onboardingRequests/{onboardingRequestId}")
    public ResponseEntity<Void> delete(Caller caller, @PathVariable UUID onboardingRequestId) {
        service.delete(onboardingRequestId, caller);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/submit")
    public RequestDto submit(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.submit(onboardingRequestId, caller);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/approve")
    public RequestDto approve(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.approve(onboardingRequestId, caller);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/reject")
    public RequestDto reject(Caller caller, @PathVariable UUID onboardingRequestId,
                             @RequestBody(required = false) RejectInput in) {
        return service.reject(onboardingRequestId, in, caller);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/requestRevision")
    public RequestDto requestRevision(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.requestRevision(onboardingRequestId, caller);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/evaluateFaultRules")
    public ResponseEntity<Void> evaluateFaultRules(Caller caller, @PathVariable UUID onboardingRequestId) {
        service.evaluateFaultRules(onboardingRequestId, caller);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/onboardingRequests/{onboardingRequestId}/comments", consumes = "application/json")
    public RequestDto addComment(Caller caller, @PathVariable UUID onboardingRequestId,
                                 @RequestBody(required = false) CommentInput in) {
        return service.addComment(onboardingRequestId, in, caller);
    }

    @PostMapping(path = "/onboardingRequests/{onboardingRequestId}/documents", consumes = "application/json")
    public RequestDto requestAdditionalDocument(Caller caller, @PathVariable UUID onboardingRequestId,
                                                @RequestBody(required = false) AdditionalDocumentInput in) {
        return service.requestAdditionalDocument(onboardingRequestId, in, caller);
    }

    @PatchMapping(path = "/onboardingRequests/{onboardingRequestId}/documents", consumes = "application/json")
    public RequestDto upload(Caller caller, @PathVariable UUID onboardingRequestId,
                             @RequestBody(required = false) UploadInput in) {
        return service.upload(onboardingRequestId, in, caller);
    }

    @GetMapping("/onboardingRequests/{onboardingRequestId}/documents/{documentId}")
    public DocumentDto document(Caller caller, @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        return service.getDocument(onboardingRequestId, documentId, caller);
    }

    @DeleteMapping("/onboardingRequests/{onboardingRequestId}/documents/{documentId}")
    public ResponseEntity<Void> deleteDocument(Caller caller, @PathVariable UUID onboardingRequestId,
                                               @PathVariable UUID documentId) {
        service.deleteDocument(onboardingRequestId, documentId, caller);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes")
    public List<EidasAttributeDto> eidasAttributes(Caller caller, @PathVariable UUID onboardingRequestId,
                                                   @PathVariable UUID documentId) {
        return service.eidasAttributes(onboardingRequestId, documentId, caller);
    }

    @PostMapping("/onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes")
    public ResponseEntity<Void> fetchEidasAttributes(Caller caller, @PathVariable UUID onboardingRequestId,
                                                     @PathVariable UUID documentId) {
        service.fetchEidasAttributes(onboardingRequestId, documentId, caller);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/onboardingRequests/{onboardingRequestId}/identityAttributes")
    public List<IdentityAttributeDto> identityAttributes(Caller caller, @PathVariable UUID onboardingRequestId) {
        return service.identityAttributes(onboardingRequestId, caller);
    }

    @PutMapping(path = "/onboardingRequests/{onboardingRequestId}/identityAttributes", consumes = "application/json")
    public ResponseEntity<Void> setIdentityAttributes(Caller caller, @PathVariable UUID onboardingRequestId,
                                                      @RequestBody(required = false) List<IdentityAttributeInput> in) {
        service.setIdentityAttributes(onboardingRequestId, in, caller);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/onboardingData")
    public UserOnboardingDataDto userOnboardingData(Caller caller) {
        return service.userOnboardingData(caller);
    }
}
