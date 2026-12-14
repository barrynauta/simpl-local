package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.dto.OffboardingCreateRequest;
import eu.europa.ec.simpl.offboarding.dto.OffboardingResponse;
import eu.europa.ec.simpl.offboarding.service.OffboardingService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The Offboardings resource (offboardParticipant, getOffboarding). */
@RestController
@RequestMapping("/v1/participants/{participantId}/offboardings")
public class OffboardingController {

    private final OffboardingService service;

    public OffboardingController(OffboardingService service) {
        this.service = service;
    }

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OffboardingResponse> offboard(
            @Valid @RequestBody OffboardingCreateRequest body, @PathVariable UUID participantId) {
        OffboardingResponse response = service.offboard(participantId, body.reason());
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(location(participantId, response.id()))
                .body(response);
    }

    @GetMapping(path = "/{offboardingId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OffboardingResponse> get(@PathVariable UUID participantId, @PathVariable UUID offboardingId) {
        return ResponseEntity.ok(service.get(participantId, offboardingId));
    }

    private static URI location(UUID participantId, UUID offboardingId) {
        return URI.create("/v1/participants/" + participantId + "/offboardings/" + offboardingId);
    }
}
