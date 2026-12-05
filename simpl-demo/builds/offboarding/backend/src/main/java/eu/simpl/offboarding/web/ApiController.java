package eu.simpl.offboarding.web;

import eu.simpl.offboarding.domain.ApiException;
import eu.simpl.offboarding.domain.Domain.CheckOutcome;
import eu.simpl.offboarding.domain.Domain.ForcedOffboardingRequest;
import eu.simpl.offboarding.domain.Domain.Offboarding;
import eu.simpl.offboarding.domain.Domain.RequestState;
import eu.simpl.offboarding.service.ForcedRequestService;
import eu.simpl.offboarding.service.OffboardingService;
import eu.simpl.offboarding.service.OffboardingService.Caller;
import eu.simpl.offboarding.store.Store;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** The Offboarding API (offboarding-v1.yaml): five operations under /v1. */
@RestController
@RequestMapping("/v1/participants/{participantId}")
public class ApiController {
    private static final Pattern UUID_RE =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private final OffboardingService offboarding;
    private final ForcedRequestService forced;
    private final Store store;
    private final ObjectMapper json;

    public ApiController(OffboardingService offboarding, ForcedRequestService forced, Store store, ObjectMapper json) {
        this.offboarding = offboarding;
        this.forced = forced;
        this.store = store;
        this.json = json.rebuild().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    }

    @PostMapping("/offboardings")
    public ResponseEntity<String> offboard(@PathVariable String participantId,
                                           @RequestBody(required = false) byte[] body,
                                           @AuthenticationPrincipal Jwt jwt) {
        UUID pid = uuid(participantId, "participantId");
        String reason = reason(body);
        Offboarding o = offboarding.offboard(pid, reason, caller(jwt));
        return created("/v1/participants/" + pid + "/offboardings/" + o.id(), offboardingJson(o));
    }

    @GetMapping("/offboardings/{offboardingId}")
    public ResponseEntity<String> get(@PathVariable String participantId, @PathVariable String offboardingId) {
        UUID pid = uuid(participantId, "participantId");
        UUID oid = uuid(offboardingId, "offboardingId");
        Offboarding o = store.findEnded(pid, oid)
                .orElseThrow(() -> ApiException.notFound("No ended off-boarding attempt with this id."));
        return ok(offboardingJson(o));
    }

    @PostMapping("/forcedOffboardingRequests")
    public ResponseEntity<String> createForced(@PathVariable String participantId,
                                               @RequestBody(required = false) byte[] body,
                                               @AuthenticationPrincipal Jwt jwt) {
        UUID pid = uuid(participantId, "participantId");
        String reason = reason(body);
        ForcedOffboardingRequest r = forced.create(pid, reason, jwt.getSubject());
        return created("/v1/participants/" + pid + "/forcedOffboardingRequests/" + r.id(), requestJson(r));
    }

    @GetMapping("/forcedOffboardingRequests")
    public ResponseEntity<String> listForced(@PathVariable String participantId, HttpServletRequest req) {
        UUID pid = uuid(participantId, "participantId");
        List<RequestState> states = states(req.getParameterValues("states"));
        List<Map<String, Object>> items = new ArrayList<>();
        forced.list(pid, states).forEach(r -> items.add(requestJson(r)));
        return ok(Map.of("items", items));
    }

    @PostMapping("/forcedOffboardingRequests/{requestId}/confirmation")
    public ResponseEntity<String> confirm(@PathVariable String participantId, @PathVariable String requestId,
                                          @AuthenticationPrincipal Jwt jwt) {
        UUID pid = uuid(participantId, "participantId");
        UUID rid = uuid(requestId, "requestId");
        Offboarding o = offboarding.confirm(pid, rid, caller(jwt));
        return created("/v1/participants/" + pid + "/offboardings/" + o.id(), offboardingJson(o));
    }

    @PostMapping("/forcedOffboardingRequests/{requestId}/cancellation")
    public ResponseEntity<String> cancel(@PathVariable String participantId, @PathVariable String requestId,
                                         @AuthenticationPrincipal Jwt jwt) {
        UUID pid = uuid(participantId, "participantId");
        UUID rid = uuid(requestId, "requestId");
        return ok(requestJson(forced.cancel(pid, rid, jwt.getSubject())));
    }

    // ---- input ----

    static UUID uuid(String s, String name) {
        if (s == null || !UUID_RE.matcher(s).matches()) {
            throw ApiException.invalidInput(name + " must be a UUID.");
        }
        return UUID.fromString(s);
    }

    /** Body {reason}: no other member, 20 to 2000 characters, not only white space (V1). */
    String reason(byte[] body) {
        if (body == null || body.length == 0) {
            throw ApiException.invalidInput("A body with a reason is required.");
        }
        JsonNode n;
        try {
            n = json.readTree(new String(body, StandardCharsets.UTF_8));
        } catch (JacksonException e) {
            throw ApiException.invalidInput("The body is not valid JSON.");
        }
        if (n == null || !n.isObject()) {
            throw ApiException.invalidInput("The body must be a JSON object.");
        }
        Set<String> names = new HashSet<>(n.propertyNames());
        names.remove("reason");
        if (!names.isEmpty()) {
            throw ApiException.invalidInput("Unknown member in the body.");
        }
        JsonNode r = n.get("reason");
        if (r == null || !r.isString()) {
            throw ApiException.invalidInput("reason is required and must be a string.");
        }
        String reason = r.asString();
        int len = reason.codePointCount(0, reason.length());
        if (len < 20 || len > 2000) {
            throw ApiException.invalidInput("reason must have 20 to 2000 characters.");
        }
        if (reason.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c)
                || c == 0xFEFF)) {
            throw ApiException.invalidInput("reason must not be only white space.");
        }
        return reason;
    }

    static List<RequestState> states(String[] values) {
        if (values == null) {
            return List.of();
        }
        List<RequestState> out = new ArrayList<>();
        for (String v : values) {
            for (String part : v.split(",", -1)) {
                try {
                    RequestState s = RequestState.valueOf(part);
                    if (out.contains(s)) {
                        throw ApiException.invalidInput("states must not repeat a value.");
                    }
                    out.add(s);
                } catch (IllegalArgumentException e) {
                    throw ApiException.invalidInput("states holds an unknown value.");
                }
            }
        }
        return out;
    }

    private static Caller caller(Jwt jwt) {
        return new Caller(jwt.getSubject(), jwt.getTokenValue());
    }

    // ---- output ----

    static Map<String, Object> offboardingJson(Offboarding o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.id());
        m.put("participant", Map.of("id", o.participantId(), "status", o.participantStatus().name()));
        m.put("requestedBy", o.requestedBy());
        m.put("requestedAt", o.requestedAt().toString());
        m.put("reason", o.reason());
        m.put("finishedAt", o.finishedAt().toString());
        m.put("result", o.result().name());
        List<Map<String, Object>> checks = new ArrayList<>();
        for (CheckOutcome c : o.checks() == null ? List.<CheckOutcome>of() : o.checks()) {
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("check", c.check().name());
            cm.put("outcome", c.outcome().name());
            if (c.activeCount() != null) {
                cm.put("activeCount", c.activeCount());
            }
            checks.add(cm);
        }
        m.put("checks", checks);
        m.put("revokedCredentials", o.revokedCredentials());
        m.put("failedRevocations", o.failedRevocations());
        m.put("disabledAccounts", o.disabledAccounts());
        m.put("disabledUserIds", o.disabledUserIds() == null ? List.of() : o.disabledUserIds());
        m.put("failedAccounts", o.failedAccounts());
        m.put("notification", o.notification().name());
        if (o.recovered()) {
            m.put("recovered", true);
        }
        if (o.forcedRequest() != null) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("id", o.forcedRequest().id());
            f.put("requestedBy", o.forcedRequest().requestedBy());
            f.put("confirmedBy", o.forcedRequest().confirmedBy());
            f.put("reason", o.forcedRequest().reason());
            m.put("forcedRequest", f);
        }
        return m;
    }

    static Map<String, Object> requestJson(ForcedOffboardingRequest r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.id());
        m.put("participantId", r.participantId());
        m.put("state", r.state().name());
        m.put("reason", r.reason());
        m.put("basedOnOffboardingId", r.basedOnOffboardingId());
        m.put("requestedBy", r.requestedBy());
        m.put("requestedAt", r.requestedAt().toString());
        m.put("expiresAt", r.expiresAt().toString());
        if (r.confirmedBy() != null) {
            m.put("confirmedBy", r.confirmedBy());
        }
        if (r.offboardingId() != null) {
            m.put("offboardingId", r.offboardingId());
        }
        if (r.cancelledBy() != null) {
            m.put("cancelledBy", r.cancelledBy());
        }
        return m;
    }

    private ResponseEntity<String> ok(Object body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json.writeValueAsString(body));
    }

    private ResponseEntity<String> created(String location, Object body) {
        return ResponseEntity.created(URI.create(location)).contentType(MediaType.APPLICATION_JSON)
                .body(json.writeValueAsString(body));
    }
}
