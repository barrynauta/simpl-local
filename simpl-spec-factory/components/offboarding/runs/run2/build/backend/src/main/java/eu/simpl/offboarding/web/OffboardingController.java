package eu.simpl.offboarding.web;

import eu.simpl.offboarding.domain.ApiProblem;
import eu.simpl.offboarding.domain.ProblemType;
import eu.simpl.offboarding.domain.Types.ForcedRequestState;
import eu.simpl.offboarding.service.ForcedRequests;
import eu.simpl.offboarding.service.OffboardingService;
import eu.simpl.offboarding.service.OffboardingService.Operator;
import eu.simpl.offboarding.service.Views;
import eu.simpl.offboarding.store.Json;
import eu.simpl.offboarding.store.OffboardingStore;
import eu.simpl.offboarding.store.Records.Attempt;
import eu.simpl.offboarding.store.Records.ForcedRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** The six operations of offboarding-v1.yaml. */
@RestController
@RequestMapping("/v1/participants/{participantId}")
public class OffboardingController {

    private static final Pattern UUID_TEXT =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final Pattern NOT_ONLY_SPACES = Pattern.compile("\\S");

    private final OffboardingService service;
    private final ForcedRequests forced;
    private final OffboardingStore store;

    public OffboardingController(OffboardingService service, ForcedRequests forced, OffboardingStore store) {
        this.service = service;
        this.forced = forced;
        this.store = store;
    }

    @PostMapping("/offboardings")
    public ResponseEntity<Map<String, Object>> offboard(@PathVariable String participantId, HttpServletRequest request,
                                                        JwtAuthenticationToken auth) {
        UUID pid = uuid(participantId, "participantId");
        String reason = reason(request);
        Attempt attempt = service.offboard(pid, reason, operator(auth));
        return created(attempt);
    }

    @GetMapping("/offboardings/{offboardingId}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable String participantId,
                                                   @PathVariable String offboardingId) {
        UUID pid = uuid(participantId, "participantId");
        UUID id = uuid(offboardingId, "offboardingId");
        Attempt attempt = guard(() -> store.findAttempt(pid, id)).orElseThrow(
                () -> new ApiProblem(ProblemType.RESOURCE_NOT_FOUND, "The off-boarding attempt does not exist"));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(Views.attempt(attempt));
    }

    @PostMapping("/forcedOffboardingRequests")
    public ResponseEntity<Map<String, Object>> createForced(@PathVariable String participantId,
                                                            HttpServletRequest request, JwtAuthenticationToken auth) {
        UUID pid = uuid(participantId, "participantId");
        String reason = reason(request);
        ForcedRequest r = forced.create(pid, reason, auth.getName());
        return ResponseEntity.created(URI.create("/v1/participants/" + pid + "/forcedOffboardingRequests/" + r.id()))
                .contentType(MediaType.APPLICATION_JSON).body(Views.forced(r, Instant.now()));
    }

    @GetMapping("/forcedOffboardingRequests")
    public ResponseEntity<Map<String, Object>> listForced(@PathVariable String participantId,
                                                          HttpServletRequest request) {
        UUID pid = uuid(participantId, "participantId");
        Set<ForcedRequestState> states = states(request.getParameterValues("states"));
        Instant now = Instant.now();
        List<Map<String, Object>> items = forced.list(pid, states).stream().map(r -> Views.forced(r, now)).toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", items);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }

    @PostMapping("/forcedOffboardingRequests/{requestId}/confirmation")
    public ResponseEntity<Map<String, Object>> confirm(@PathVariable String participantId,
                                                       @PathVariable String requestId, JwtAuthenticationToken auth) {
        UUID pid = uuid(participantId, "participantId");
        UUID rid = uuid(requestId, "requestId");
        return created(service.confirmForced(pid, rid, operator(auth), forced));
    }

    @PostMapping("/forcedOffboardingRequests/{requestId}/cancellation")
    public ResponseEntity<Map<String, Object>> cancel(@PathVariable String participantId,
                                                      @PathVariable String requestId, JwtAuthenticationToken auth) {
        UUID pid = uuid(participantId, "participantId");
        UUID rid = uuid(requestId, "requestId");
        ForcedRequest r = forced.cancel(pid, rid, auth.getName());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(Views.forced(r, Instant.now()));
    }

    // ------------------------------------------------------------------ helpers

    private static ResponseEntity<Map<String, Object>> created(Attempt attempt) {
        URI location = URI.create("/v1/participants/" + attempt.start().participantId() + "/offboardings/"
                + attempt.start().id());
        return ResponseEntity.created(location).contentType(MediaType.APPLICATION_JSON).body(Views.attempt(attempt));
    }

    private static Operator operator(JwtAuthenticationToken auth) {
        return new Operator(auth.getName(), auth.getToken().getTokenValue());
    }

    static UUID uuid(String value, String name) {
        if (value == null || !UUID_TEXT.matcher(value).matches()) {
            throw new ApiProblem(ProblemType.INVALID_INPUT, "Path parameter '" + name + "' must be a UUID");
        }
        return UUID.fromString(value);
    }

    /** The body {reason} of OffboardingCreate and ForcedOffboardingRequestCreate (V1, m28). */
    static String reason(HttpServletRequest request) {
        Object raw = request.getAttribute(RequestAttributes.BODY);
        String text = raw == null ? "" : raw.toString();
        JsonNode body;
        try {
            body = Json.read(text);
        } catch (RuntimeException e) {
            throw new ApiProblem(ProblemType.INVALID_INPUT, "The request body is not valid JSON");
        }
        if (body == null || !body.isObject()) {
            throw new ApiProblem(ProblemType.INVALID_INPUT, "The request body must be an object with a reason");
        }
        for (String name : body.propertyNames()) {
            if (!"reason".equals(name)) {
                throw new ApiProblem(ProblemType.INVALID_INPUT, "Unknown member in the request body");
            }
        }
        JsonNode reason = body.get("reason");
        if (reason == null || !reason.isString()) {
            throw new ApiProblem(ProblemType.INVALID_INPUT, "A reason is required");
        }
        String value = reason.asString();
        int length = value.codePointCount(0, value.length());
        if (length < 20 || length > 2000 || !NOT_ONLY_SPACES.matcher(value).find()) {
            throw new ApiProblem(ProblemType.INVALID_INPUT, "The reason must have 20 to 2000 characters, not only spaces");
        }
        return value;
    }

    static Set<ForcedRequestState> states(String[] values) {
        Set<ForcedRequestState> states = EnumSet.noneOf(ForcedRequestState.class);
        if (values == null) {
            return states;
        }
        for (String v : values) {
            try {
                if (!states.add(ForcedRequestState.valueOf(v))) {
                    throw new ApiProblem(ProblemType.INVALID_INPUT, "Query parameter 'states' repeats a value");
                }
            } catch (IllegalArgumentException | NullPointerException e) {
                throw new ApiProblem(ProblemType.INVALID_INPUT, "Query parameter 'states' has a value that is not allowed");
            }
        }
        return states;
    }

    private static <T> T guard(java.util.function.Supplier<T> work) {
        try {
            return work.get();
        } catch (org.springframework.dao.DataAccessException e) {
            throw new ApiProblem(ProblemType.DEPENDENCY_UNAVAILABLE, "The store of the service is unavailable");
        }
    }
}
