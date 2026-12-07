package eu.simpl.offboarding.web;

import eu.simpl.offboarding.api.ForcedService;
import eu.simpl.offboarding.api.Json;
import eu.simpl.offboarding.api.OffboardingService;
import eu.simpl.offboarding.api.OffboardingService.Operator;
import eu.simpl.offboarding.domain.Model.RequestState;
import eu.simpl.offboarding.store.Attempt;
import eu.simpl.offboarding.store.ForcedRequest;
import eu.simpl.offboarding.store.Store;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The six operations of offboarding-v1.yaml, with the D5 order of checks (refined by D120). */
@RestController
public class OffboardingController {
    private final OffboardingService offboarding;
    private final ForcedService forced;
    private final Store store;
    private final Json json;
    private final JsonMapper mapper;
    private final RequestGate gate;

    public OffboardingController(OffboardingService offboarding, ForcedService forced, Store store, Json json,
                                 JsonMapper mapper, RequestGate gate) {
        this.offboarding = offboarding;
        this.forced = forced;
        this.store = store;
        this.json = json;
        this.mapper = mapper;
        this.gate = gate;
    }

    @PostMapping("/v1/participants/{participantId}/offboardings")
    public ResponseEntity<byte[]> offboard(@PathVariable String participantId, HttpServletRequest request,
                                           @AuthenticationPrincipal Jwt jwt) {
        String reason = gate.reasonBody(request);
        gate.accept(request);
        gate.uuid("participantId", participantId);
        Attempt a = offboarding.offboard(participantId.toLowerCase(), reason, operator(jwt));
        return created("/v1/participants/" + a.participantId() + "/offboardings/" + a.id(), json.attemptMap(a));
    }

    @GetMapping("/v1/participants/{participantId}/offboardings/{offboardingId}")
    public ResponseEntity<byte[]> get(@PathVariable String participantId, @PathVariable String offboardingId,
                                      HttpServletRequest request) {
        gate.accept(request);
        gate.uuid("participantId", participantId);
        gate.uuid("offboardingId", offboardingId);
        Attempt a = OffboardingServiceAccess.db(() -> store.findAttempt(offboardingId))
                .filter(x -> x.participantId().equalsIgnoreCase(participantId))
                .orElseThrow(() -> ApiException.notFound("The off-boarding attempt does not exist"));
        return ok(json.attemptMap(a));
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests")
    public ResponseEntity<byte[]> createForced(@PathVariable String participantId, HttpServletRequest request,
                                               @AuthenticationPrincipal Jwt jwt) {
        String reason = gate.reasonBody(request);
        gate.accept(request);
        gate.uuid("participantId", participantId);
        ForcedRequest r = forced.create(participantId.toLowerCase(), reason, operator(jwt));
        return created("/v1/participants/" + r.participantId() + "/forcedOffboardingRequests/" + r.id(),
                json.requestMap(r));
    }

    @GetMapping("/v1/participants/{participantId}/forcedOffboardingRequests")
    public ResponseEntity<byte[]> listForced(@PathVariable String participantId, HttpServletRequest request) {
        gate.accept(request);
        gate.uuid("participantId", participantId);
        List<RequestState> states = states(request.getParameterValues("states"));
        List<Map<String, Object>> items = new ArrayList<>();
        forced.list(participantId.toLowerCase(), states).forEach(r -> items.add(json.requestMap(r)));
        return ok(Map.of("items", items));
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation")
    public ResponseEntity<byte[]> confirm(@PathVariable String participantId, @PathVariable String requestId,
                                          HttpServletRequest request, @AuthenticationPrincipal Jwt jwt) {
        gate.accept(request);
        gate.uuid("participantId", participantId);
        gate.uuid("requestId", requestId);
        Attempt a = forced.confirm(participantId.toLowerCase(), requestId.toLowerCase(), operator(jwt));
        return created("/v1/participants/" + a.participantId() + "/offboardings/" + a.id(), json.attemptMap(a));
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation")
    public ResponseEntity<byte[]> cancel(@PathVariable String participantId, @PathVariable String requestId,
                                         HttpServletRequest request, @AuthenticationPrincipal Jwt jwt) {
        gate.accept(request);
        gate.uuid("participantId", participantId);
        gate.uuid("requestId", requestId);
        ForcedRequest r = forced.cancel(participantId.toLowerCase(), requestId.toLowerCase(), operator(jwt));
        return ok(json.requestMap(r));
    }

    static List<RequestState> states(String[] values) {
        Set<RequestState> out = new LinkedHashSet<>();
        if (values == null) {
            return List.of();
        }
        for (String v : values) {
            for (String part : v.split(",", -1)) {
                try {
                    if (!out.add(RequestState.valueOf(part.trim()))) {
                        throw ApiException.badInput("Query parameter 'states' must not repeat a value");
                    }
                } catch (IllegalArgumentException e) {
                    throw ApiException.badInput("Query parameter 'states' has a value that is not allowed");
                }
            }
        }
        return List.copyOf(out);
    }

    private static Operator operator(Jwt jwt) {
        return new Operator(jwt.getSubject(), jwt.getTokenValue());
    }

    private ResponseEntity<byte[]> ok(Object body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsBytes(body));
    }

    private ResponseEntity<byte[]> created(String location, Object body) {
        return ResponseEntity.status(201).header(HttpHeaders.LOCATION, location)
                .contentType(MediaType.APPLICATION_JSON).body(mapper.writeValueAsBytes(body));
    }
}
