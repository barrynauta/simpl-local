package eu.simpl.offboarding.web;

import eu.simpl.offboarding.config.SecurityConfig;
import eu.simpl.offboarding.domain.Reasons;
import eu.simpl.offboarding.observability.Json;
import eu.simpl.offboarding.service.ForcedRequestService;
import eu.simpl.offboarding.service.OffboardingService;
import eu.simpl.offboarding.service.Plan;
import eu.simpl.offboarding.store.AttemptRecord;
import eu.simpl.offboarding.store.ForcedRequestStore;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** The operations of offboarding-v1.yaml. The request gate has already applied the D5 order up to 400. */
@RestController
public class OffboardingController {

    private final OffboardingService offboarding;
    private final ForcedRequestService forced;

    public OffboardingController(OffboardingService offboarding, ForcedRequestService forced) {
        this.offboarding = offboarding;
        this.forced = forced;
    }

    @PostMapping("/v1/participants/{participantId}/offboardings")
    public ResponseEntity<Map<String, Object>> offboardParticipant(@PathVariable String participantId, HttpServletRequest request) {
        UUID p = UUID.fromString(participantId);
        String reason = reason(request);
        AttemptRecord record = offboarding.offboard(p, reason, operator(request));
        return ResponseEntity.created(URI.create("/v1/participants/" + p + "/offboardings/" + record.id()))
                .contentType(MediaType.APPLICATION_JSON).body(record.toJson());
    }

    @GetMapping("/v1/participants/{participantId}/offboardings/{offboardingId}")
    public ResponseEntity<Map<String, Object>> getOffboarding(@PathVariable String participantId, @PathVariable String offboardingId) {
        AttemptRecord record = offboarding.get(UUID.fromString(participantId), UUID.fromString(offboardingId));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(record.toJson());
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests")
    public ResponseEntity<Map<String, Object>> createForcedOffboardingRequest(@PathVariable String participantId, HttpServletRequest request) {
        UUID p = UUID.fromString(participantId);
        String reason = reason(request);
        ForcedRequestStore.Request created = forced.create(p, reason, operator(request));
        return ResponseEntity.created(URI.create("/v1/participants/" + p + "/forcedOffboardingRequests/" + created.id()))
                .contentType(MediaType.APPLICATION_JSON).body(created.toJson(forced.clockNow()));
    }

    @GetMapping("/v1/participants/{participantId}/forcedOffboardingRequests")
    public ResponseEntity<Map<String, Object>> listForcedOffboardingRequests(@PathVariable String participantId, HttpServletRequest request) {
        List<String> states = QueryStrings.states(request.getQueryString());
        var now = forced.clockNow();
        var items = forced.list(UUID.fromString(participantId), states).stream().map(r -> r.toJson(now)).toList();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(Map.of("items", items));
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation")
    public ResponseEntity<Map<String, Object>> confirmForcedOffboardingRequest(@PathVariable String participantId, @PathVariable String requestId,
                                                                               HttpServletRequest request) {
        UUID p = UUID.fromString(participantId);
        AttemptRecord record = forced.confirm(p, UUID.fromString(requestId), operator(request));
        return ResponseEntity.created(URI.create("/v1/participants/" + p + "/offboardings/" + record.id()))
                .contentType(MediaType.APPLICATION_JSON).body(record.toJson());
    }

    @PostMapping("/v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation")
    public ResponseEntity<Map<String, Object>> cancelForcedOffboardingRequest(@PathVariable String participantId, @PathVariable String requestId,
                                                                              HttpServletRequest request) {
        ForcedRequestStore.Request cancelled = forced.cancel(UUID.fromString(participantId), UUID.fromString(requestId), operator(request));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(cancelled.toJson(forced.clockNow()));
    }

    @GetMapping(value = "/v1/openapi.yaml", produces = "application/yaml")
    public ResponseEntity<String> openapi() throws java.io.IOException {
        String yaml = new ClassPathResource("openapi/offboarding-v1.yaml").getContentAsString(StandardCharsets.UTF_8);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/yaml")).body(yaml);
    }

    static Plan.Operator operator(HttpServletRequest request) {
        return new Plan.Operator((String) request.getAttribute(SecurityConfig.ATTR_USER), (String) request.getAttribute(SecurityConfig.ATTR_TOKEN));
    }

    /** The body as OffboardingCreate / ForcedOffboardingRequestCreate: exactly one member 'reason' (additionalProperties false). */
    static String reason(HttpServletRequest request) {
        byte[] bytes = (byte[]) request.getAttribute(RequestGateFilter.ATTR_BODY);
        String text = bytes == null ? null : decodeUtf8(bytes);
        JsonNode node = Json.parse(text);
        if (node == null || !node.isObject()) {
            throw ApiException.invalidInput("The request body must be a JSON object with member 'reason'");
        }
        for (Iterator<String> names = node.propertyNames().iterator(); names.hasNext(); ) {
            String name = names.next();
            if (!"reason".equals(name)) {
                throw ApiException.invalidInput("Member '" + truncate(name) + "' is not allowed");
            }
        }
        JsonNode reason = node.get("reason");
        if (reason != null && !reason.isString()) {
            throw ApiException.invalidInput("Member 'reason' must be a string");
        }
        String value = reason == null ? null : reason.asString();
        Reasons.problem(value).ifPresent(problem -> {
            throw ApiException.invalidInput(problem);
        });
        return value;
    }

    private static String decodeUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            throw ApiException.invalidInput("The request body is not valid UTF-8");
        }
    }

    private static String truncate(String value) {
        return value.length() > 64 ? value.substring(0, 64) : value;
    }
}
