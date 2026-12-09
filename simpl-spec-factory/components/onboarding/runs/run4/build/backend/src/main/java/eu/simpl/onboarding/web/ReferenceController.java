package eu.simpl.onboarding.web;

import eu.simpl.onboarding.service.ReferenceService;
import eu.simpl.onboarding.web.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.web.Dtos.MimeTypeDto;
import eu.simpl.onboarding.web.Dtos.MimeTypeInput;
import eu.simpl.onboarding.web.Dtos.MimeTypePage;
import eu.simpl.onboarding.web.Dtos.ParticipantTypeDto;
import eu.simpl.onboarding.web.Dtos.StatusDto;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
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

/** Participant types, statuses, MIME types and eIDAS attributes (onboarding v1). */
@RestController
@RequestMapping(path = "/v1", produces = {"application/json", "application/problem+json"})
public class ReferenceController {

    private final ReferenceService service;

    public ReferenceController(ReferenceService service) {
        this.service = service;
    }

    /** Public: the gateway lets it through without a token. */
    @GetMapping("/participantTypes")
    public List<ParticipantTypeDto> participantTypes() {
        return service.participantTypes();
    }

    @GetMapping("/onboardingStatus")
    public List<StatusDto> statuses(Caller caller) {
        return service.statuses();
    }

    @PatchMapping("/onboardingStatus/{onboardingStatusId}")
    public ResponseEntity<Void> setLabel(Caller caller, @PathVariable UUID onboardingStatusId,
                                         @RequestParam(required = false) String label) {
        service.setLabel(onboardingStatusId, label);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/mimeTypes")
    public MimeTypePage mimeTypes(Caller caller, @RequestParam(required = false) Integer page,
                                  @RequestParam(required = false) Integer size,
                                  @RequestParam(required = false) List<String> sort) {
        return service.mimeTypes(page, size, sort);
    }

    @GetMapping("/mimeTypes/supported")
    public List<String> supported(Caller caller, @RequestParam(required = false) String search) {
        return service.supportedMimeTypes(search);
    }

    /**
     * The literal path /mimeTypes/supported would otherwise match the {mimeTypeId} mappings for
     * PUT and DELETE and answer 400. Only GET is declared, so other methods answer 405.
     */
    @RequestMapping(path = "/mimeTypes/supported", method = {org.springframework.web.bind.annotation.RequestMethod.PUT,
            org.springframework.web.bind.annotation.RequestMethod.DELETE,
            org.springframework.web.bind.annotation.RequestMethod.PATCH,
            org.springframework.web.bind.annotation.RequestMethod.POST})
    public void supportedOtherMethods(jakarta.servlet.http.HttpServletRequest req)
            throws org.springframework.web.HttpRequestMethodNotSupportedException {
        throw new org.springframework.web.HttpRequestMethodNotSupportedException(req.getMethod(), List.of("GET"));
    }

    @PostMapping(path = "/mimeTypes", consumes = "application/json")
    public ResponseEntity<MimeTypeDto> createMimeType(Caller caller, @RequestBody(required = false) MimeTypeInput in) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createMimeType(in));
    }

    @GetMapping("/mimeTypes/{mimeTypeId}")
    public MimeTypeDto mimeType(Caller caller, @PathVariable UUID mimeTypeId) {
        return service.mimeType(mimeTypeId);
    }

    @PutMapping(path = "/mimeTypes/{mimeTypeId}", consumes = "application/json")
    public MimeTypeDto updateMimeType(Caller caller, @PathVariable UUID mimeTypeId,
                                      @RequestBody(required = false) MimeTypeInput in) {
        return service.updateMimeType(mimeTypeId, in);
    }

    @DeleteMapping("/mimeTypes/{mimeTypeId}")
    public ResponseEntity<Void> deleteMimeType(Caller caller, @PathVariable UUID mimeTypeId) {
        service.deleteMimeType(mimeTypeId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/eidasAttributes")
    public List<EidasAttributeDto> eidasAttributes(Caller caller) {
        return service.eidasAttributes();
    }
}
