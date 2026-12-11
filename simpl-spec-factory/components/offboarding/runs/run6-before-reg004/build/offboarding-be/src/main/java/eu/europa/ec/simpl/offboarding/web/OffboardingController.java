package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.client.CallContext;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.Model.RequestState;
import eu.europa.ec.simpl.offboarding.service.ForcedRequestService;
import eu.europa.ec.simpl.offboarding.service.OffboardingService;
import eu.europa.ec.simpl.offboarding.service.OffboardingView;
import eu.europa.ec.simpl.offboarding.store.Store;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** The six operations of offboarding-v1.yaml; validation is done by the gate filter in the order of D153. */
@RestController
public class OffboardingController {
    private final OffboardingService offboarding;
    private final ForcedRequestService forced;
    private final Store store;
    private final OffboardingProperties props;
    private final CallLog callLog;
    private final ObjectProvider<Tracer> tracer;
    private final ObjectProvider<Propagator> propagator;

    public OffboardingController(
            OffboardingService offboarding,
            ForcedRequestService forced,
            Store store,
            OffboardingProperties props,
            CallLog callLog,
            ObjectProvider<Tracer> tracer,
            ObjectProvider<Propagator> propagator) {
        this.offboarding = offboarding;
        this.forced = forced;
        this.store = store;
        this.props = props;
        this.callLog = callLog;
        this.tracer = tracer;
        this.propagator = propagator;
    }

    private CallContext ctx(HttpServletRequest req, Jwt jwt) {
        String traceparent = null;
        Tracer t = tracer.getIfAvailable();
        Propagator pr = propagator.getIfAvailable();
        if (t != null && pr != null && t.currentTraceContext().context() != null) {
            Map<String, String> h = new HashMap<>();
            pr.inject(t.currentTraceContext().context(), h, Map::put);
            traceparent = h.get("traceparent");
        }
        return new CallContext(
                RequestContext.attr(req, RequestContext.CORRELATION),
                traceparent,
                jwt,
                Instant.now().plus(props.callDeadline()));
    }

    private static <T> ResponseEntity<T> json(ResponseEntity.BodyBuilder b, T body) {
        return b.contentType(MediaType.APPLICATION_JSON).body(body);
    }

    @PostMapping("/v1/participants/{participantId}/offboardings")
    public ResponseEntity<OffboardingView> offboard(
            @PathVariable String participantId, HttpServletRequest req, @AuthenticationPrincipal Jwt jwt) {
        String reason = RequestContext.attr(req, RequestContext.REASON);
        OffboardingView v = offboarding.offboard(participantId.toLowerCase(), reason, jwt.getSubject(), ctx(req, jwt));
        callLog.call(req, 201, null);
        return json(
                ResponseEntity.created(URI.create("/v1/participants/" + participantId + "/offboardings/" + v.id())), v);
    }

    @GetMapping("/v1/participants/{participantId}/offboardings/{offboardingId}")
    public ResponseEntity<OffboardingView> get(
            @PathVariable String participantId, @PathVariable String offboardingId, HttpServletRequest req) {
        Store.Attempt a = store.attempt(UUID.fromString(offboardingId))
                .filter(x -> x.start().participantId().equalsIgnoreCase(participantId))
                .orElseThrow(() ->
                        new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The off-boarding attempt does not exist"));
        callLog.call(req, 200, null);
        return json(ResponseEntity.ok(), OffboardingView.of(a));
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests")
    public ResponseEntity<ForcedRequestService.RequestView> create(
            @PathVariable String participantId, HttpServletRequest req, @AuthenticationPrincipal Jwt jwt) {
        String reason = RequestContext.attr(req, RequestContext.REASON);
        ForcedRequestService.RequestView v =
                forced.create(participantId.toLowerCase(), reason, jwt.getSubject(), ctx(req, jwt));
        callLog.call(req, 201, null);
        return json(
                ResponseEntity.created(
                        URI.create("/v1/participants/" + participantId + "/forcedOffboardingRequests/" + v.id())),
                v);
    }

    @GetMapping("/v1/participants/{participantId}/forcedOffboardingRequests")
    public ResponseEntity<ForcedRequestService.RequestList> list(
            @PathVariable String participantId, HttpServletRequest req, @AuthenticationPrincipal Jwt jwt) {
        Set<RequestState> states = EnumSet.noneOf(RequestState.class);
        String[] values = req.getParameterValues("states");
        if (values != null) {
            for (String v : values) {
                for (String s : v.split(",")) {
                    states.add(RequestState.valueOf(s));
                }
            }
        }
        ForcedRequestService.RequestList l = forced.list(participantId.toLowerCase(), states, ctx(req, jwt));
        callLog.call(req, 200, null);
        return json(ResponseEntity.ok(), l);
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation")
    public ResponseEntity<OffboardingView> confirm(
            @PathVariable String participantId,
            @PathVariable String requestId,
            HttpServletRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        OffboardingView v = forced.confirm(
                participantId.toLowerCase(), UUID.fromString(requestId), jwt.getSubject(), ctx(req, jwt));
        callLog.call(req, 201, null);
        return json(
                ResponseEntity.created(URI.create("/v1/participants/" + participantId + "/offboardings/" + v.id())), v);
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation")
    public ResponseEntity<ForcedRequestService.RequestView> cancel(
            @PathVariable String participantId,
            @PathVariable String requestId,
            HttpServletRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        ForcedRequestService.RequestView v =
                forced.cancel(participantId.toLowerCase(), UUID.fromString(requestId), jwt.getSubject(), ctx(req, jwt));
        callLog.call(req, 200, null);
        return json(ResponseEntity.ok(), v);
    }

    @GetMapping("/v1/openapi.yaml")
    public ResponseEntity<org.springframework.core.io.Resource> openapi() {
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("application/yaml"))
                .body(new ClassPathResource("openapi/offboarding-v1.yaml"));
    }
}
