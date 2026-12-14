package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestCreate;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestListResponse;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestResponse;
import eu.europa.ec.simpl.offboarding.dto.OffboardingResponse;
import eu.europa.ec.simpl.offboarding.service.ForcedRequestService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The Forced offboarding requests resource (AD-20, OB-R16). */
@RestController
@RequestMapping("/v1/participants/{participantId}/forcedOffboardingRequests")
public class ForcedOffboardingController {

    private final ForcedRequestService service;

    public ForcedOffboardingController(ForcedRequestService service) {
        this.service = service;
    }

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ForcedOffboardingRequestResponse> create(
            @Valid @RequestBody ForcedOffboardingRequestCreate body, @PathVariable UUID participantId) {
        ForcedOffboardingRequestResponse response = service.create(participantId, body.reason());
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(
                        URI.create("/v1/participants/" + participantId + "/forcedOffboardingRequests/" + response.id()))
                .body(response);
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ForcedOffboardingRequestListResponse> list(
            @PathVariable UUID participantId,
            @RequestParam(name = "states", required = false) Set<ForcedRequestState> states) {
        Set<ForcedRequestState> filter = states == null ? Set.of() : new LinkedHashSet<>(states);
        return ResponseEntity.ok(service.list(participantId, filter));
    }

    @PostMapping(path = "/{requestId}/confirmation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OffboardingResponse> confirm(@PathVariable UUID participantId, @PathVariable UUID requestId) {
        OffboardingResponse response = service.confirm(participantId, requestId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/v1/participants/" + participantId + "/offboardings/" + response.id()))
                .body(response);
    }

    @PostMapping(path = "/{requestId}/cancellation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ForcedOffboardingRequestResponse> cancel(
            @PathVariable UUID participantId, @PathVariable UUID requestId) {
        return ResponseEntity.ok(service.cancel(participantId, requestId));
    }
}
