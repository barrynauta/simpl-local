package eu.europa.ec.simpl.onboarding.api;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.EidasAttributeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.MimeTypeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.MimeTypePageDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.ParticipantTypeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.StatusDto;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.MimeTypeBody;
import eu.europa.ec.simpl.onboarding.security.Caller;
import eu.europa.ec.simpl.onboarding.service.ReferenceService;
import jakarta.servlet.http.HttpServletRequest;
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

/** Participant types, statuses, MIME types and the eIDAS catalogue (onboarding v1). */
@RestController
@RequestMapping("/v1")
public class ReferenceController {

    private final ReferenceService service;

    public ReferenceController(ReferenceService service) {
        this.service = service;
    }

    @GetMapping("/participantTypes")
    public List<ParticipantTypeDto> participantTypes() {
        return service.participantTypes();
    }

    @GetMapping("/onboardingStatus")
    public List<StatusDto> statuses(Caller caller) {
        return service.statuses();
    }

    @PatchMapping("/onboardingStatus/{onboardingStatusId}")
    public ResponseEntity<Void> setLabel(
            Caller caller, @PathVariable UUID onboardingStatusId, @RequestParam String label) {
        service.setLabel(onboardingStatusId, label);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/mimeTypes")
    public MimeTypePageDto mimeTypes(
            Caller caller,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            HttpServletRequest request) {
        return service.mimeTypes(page, size, request.getParameterValues("sort"));
    }

    @GetMapping("/mimeTypes/supported")
    public List<String> supported(Caller caller, @RequestParam(required = false) String search) {
        return service.supportedMimeTypes(search);
    }

    @GetMapping("/mimeTypes/{mimeTypeId}")
    public MimeTypeDto mimeType(Caller caller, @PathVariable UUID mimeTypeId) {
        return service.mimeType(mimeTypeId);
    }

    @PostMapping("/mimeTypes")
    public ResponseEntity<MimeTypeDto> createMimeType(Caller caller, @RequestBody MimeTypeBody body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createMimeType(body));
    }

    @PutMapping("/mimeTypes/{mimeTypeId}")
    public MimeTypeDto updateMimeType(Caller caller, @PathVariable UUID mimeTypeId, @RequestBody MimeTypeBody body) {
        return service.updateMimeType(mimeTypeId, body);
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
