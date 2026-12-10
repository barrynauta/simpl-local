package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.service.ForcedRequestService;
import eu.europa.ec.simpl.offboarding.service.OffboardingService;
import eu.europa.ec.simpl.offboarding.service.Operator;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The five operations of offboarding-v1.yaml; the request checks ran in {@link RequestGuardFilter}. */
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class OffboardingController {
    private static final String P = "/participants/{participantId}";
    private final OffboardingService offboardings;
    private final ForcedRequestService forced;

    @PostMapping(P + "/offboardings")
    public ResponseEntity<OffboardingRecord> offboard(
            @PathVariable String participantId, @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        UUID pid = UUID.fromString(participantId);
        String reason = (String) request.getAttribute(RequestGuardFilter.REASON);
        OffboardingRecord record = offboardings.offboard(pid, reason, operator(jwt), MDC.get("correlationId"));
        return created("/v1/participants/" + pid + "/offboardings/" + record.id(), record);
    }

    @GetMapping(P + "/offboardings/{offboardingId}")
    public ResponseEntity<OffboardingRecord> get(
            @PathVariable String participantId, @PathVariable String offboardingId) {
        OffboardingRecord record = offboardings.get(UUID.fromString(participantId), UUID.fromString(offboardingId));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(record);
    }

    @PostMapping(P + "/forcedOffboardingRequests")
    public ResponseEntity<ForcedRequest> create(
            @PathVariable String participantId, @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        UUID pid = UUID.fromString(participantId);
        String reason = (String) request.getAttribute(RequestGuardFilter.REASON);
        ForcedRequest created = forced.create(pid, reason, operator(jwt));
        return created("/v1/participants/" + pid + "/forcedOffboardingRequests/" + created.id(), created);
    }

    @GetMapping(P + "/forcedOffboardingRequests")
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, List<ForcedRequest>>> list(
            @PathVariable String participantId, HttpServletRequest request) {
        Set<RequestState> states = (Set<RequestState>) request.getAttribute(RequestGuardFilter.STATES);
        List<ForcedRequest> items = forced.list(UUID.fromString(participantId), states == null ? Set.of() : states);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(Map.of("items", items));
    }

    @PostMapping(P + "/forcedOffboardingRequests/{requestId}/confirmation")
    public ResponseEntity<OffboardingRecord> confirm(
            @PathVariable String participantId, @PathVariable String requestId, @AuthenticationPrincipal Jwt jwt) {
        UUID pid = UUID.fromString(participantId);
        OffboardingRecord record =
                forced.confirm(pid, UUID.fromString(requestId), operator(jwt), MDC.get("correlationId"));
        return created("/v1/participants/" + pid + "/offboardings/" + record.id(), record);
    }

    @PostMapping(P + "/forcedOffboardingRequests/{requestId}/cancellation")
    public ResponseEntity<ForcedRequest> cancel(
            @PathVariable String participantId, @PathVariable String requestId, @AuthenticationPrincipal Jwt jwt) {
        ForcedRequest cancelled =
                forced.cancel(UUID.fromString(participantId), UUID.fromString(requestId), operator(jwt));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(cancelled);
    }

    @GetMapping(value = "/openapi.yaml", produces = "application/yaml")
    public ResponseEntity<ClassPathResource> openapi() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/yaml"))
                .body(new ClassPathResource("openapi/offboarding-v1.yaml"));
    }

    private static Operator operator(Jwt jwt) {
        return new Operator(jwt.getSubject(), jwt);
    }

    private static <T> ResponseEntity<T> created(String location, T body) {
        return ResponseEntity.created(URI.create(location))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }
}
