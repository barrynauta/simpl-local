package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.RequestState;
import eu.europa.ec.simpl.offboarding.service.ForcedRequestService;
import eu.europa.ec.simpl.offboarding.service.OffboardingService;
import eu.europa.ec.simpl.offboarding.service.Operator;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The six operations of offboarding-v1.yaml. Input is already checked by the RequestGateFilter. */
@RestController
@RequestMapping(path = "/v1/participants/{participantId}", produces = MediaType.APPLICATION_JSON_VALUE)
public class OffboardingController {

    private final OffboardingService offboardings;
    private final ForcedRequestService forcedRequests;
    private final ApiMapper mapper;

    public OffboardingController(
            OffboardingService offboardings, ForcedRequestService forcedRequests, ApiMapper mapper) {
        this.offboardings = offboardings;
        this.forcedRequests = forcedRequests;
        this.mapper = mapper;
    }

    @PostMapping("/offboardings")
    public ResponseEntity<Dtos.Offboarding> offboardParticipant(
            HttpServletRequest request, @AuthenticationPrincipal Jwt jwt) {
        UUID participantId = ids(request).get(0);
        AttemptRecord record = offboardings.offboard(participantId, reason(request), operator(jwt));
        return created(participantId, record);
    }

    @GetMapping("/offboardings/{offboardingId}")
    public Dtos.Offboarding getOffboarding(HttpServletRequest request) {
        List<UUID> ids = ids(request);
        return mapper.toDto(offboardings.get(ids.get(0), ids.get(1)));
    }

    @PostMapping("/forcedOffboardingRequests")
    public ResponseEntity<Dtos.ForcedOffboardingRequest> createForcedOffboardingRequest(
            HttpServletRequest request, @AuthenticationPrincipal Jwt jwt) {
        UUID participantId = ids(request).get(0);
        ForcedRequest created = forcedRequests.create(participantId, reason(request), operator(jwt));
        return ResponseEntity.created(
                        URI.create("/v1/participants/" + participantId + "/forcedOffboardingRequests/" + created.id()))
                .body(mapper.toDto(created));
    }

    @GetMapping("/forcedOffboardingRequests")
    @SuppressWarnings("unchecked")
    public Dtos.ForcedOffboardingRequestList listForcedOffboardingRequests(HttpServletRequest request) {
        Set<RequestState> states = (Set<RequestState>) request.getAttribute(RequestGateFilter.STATES);
        List<Dtos.ForcedOffboardingRequest> items = forcedRequests
                .list(ids(request).get(0), states)
                .stream()
                .map(mapper::toDto)
                .toList();
        return new Dtos.ForcedOffboardingRequestList(items);
    }

    @PostMapping("/forcedOffboardingRequests/{requestId}/confirmation")
    public ResponseEntity<Dtos.Offboarding> confirmForcedOffboardingRequest(
            HttpServletRequest request, @AuthenticationPrincipal Jwt jwt) {
        List<UUID> ids = ids(request);
        AttemptRecord record = offboardings.confirm(ids.get(0), ids.get(1), operator(jwt));
        return created(ids.get(0), record);
    }

    @PostMapping("/forcedOffboardingRequests/{requestId}/cancellation")
    public Dtos.ForcedOffboardingRequest cancelForcedOffboardingRequest(
            HttpServletRequest request, @AuthenticationPrincipal Jwt jwt) {
        List<UUID> ids = ids(request);
        return mapper.toDto(forcedRequests.cancel(ids.get(0), ids.get(1), operator(jwt)));
    }

    private ResponseEntity<Dtos.Offboarding> created(UUID participantId, AttemptRecord record) {
        return ResponseEntity.created(URI.create("/v1/participants/" + participantId + "/offboardings/" + record.id()))
                .body(mapper.toDto(record));
    }

    @SuppressWarnings("unchecked")
    private static List<UUID> ids(HttpServletRequest request) {
        return (List<UUID>) request.getAttribute(RequestGateFilter.PATH_IDS);
    }

    private static String reason(HttpServletRequest request) {
        return (String) request.getAttribute(RequestGateFilter.REASON);
    }

    static Operator operator(Jwt jwt) {
        return new Operator(jwt.getSubject(), jwt.getTokenValue());
    }
}
