package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.domebridge.adapter.in.rest.ApiOperation.Paths;
import eu.europa.ec.simpl.domebridge.application.OfferingService;
import eu.europa.ec.simpl.domebridge.domain.Offering;
import eu.europa.ec.simpl.domebridge.domain.OfferingState;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** I6: the offering records, for the GA AI services. */
@RestController
@RequestMapping(Paths.BASE)
class OfferingController {

    private static final String AI_SERVICE_ID = "aiServiceId";
    private static final String AI_SERVICE_VERSION = "aiServiceVersion";
    private static final int MAX_VERSION = 50;
    private static final int MAX_DESCRIPTION_PROPERTIES = 100;
    private static final int MAX_DESCRIPTION_BYTES = 64 * 1024;
    private static final String ID_REASON = "must be 1 to 200 letters, digits, dots, hyphens, underscores or tildes";

    private final OfferingService offerings;

    OfferingController(OfferingService offerings) {
        this.offerings = offerings;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record OfferingBody(
            String aiServiceId,
            String aiServiceVersion,
            OfferingState state,
            String domeOfferingId,
            String href,
            String failureReason,
            int attempts,
            Instant updatedAt,
            String environment) {}

    @PostMapping(Paths.OFFERINGS)
    ResponseEntity<OfferingBody> publishOffering(HttpServletRequest request) {
        JsonBody body = JsonBody.of(request);
        String aiServiceId = body.checkedText(
                AI_SERVICE_ID,
                body.requiredText(AI_SERVICE_ID, Integer.MAX_VALUE),
                TextRules::isAiServiceId,
                ID_REASON);
        RequestFacts.target(request, aiServiceId);
        String version = version(body);
        ObjectNode description = description(body);
        body.requireValid();
        OfferingService.Order order = offerings.publish(aiServiceId, version, description, RequestFacts.user(request));
        if (!order.accepted()) {
            return ResponseEntity.ok(answer(order.offering()));
        }
        return ResponseEntity.accepted()
                .header(HttpHeaders.LOCATION, Paths.BASE + Paths.OFFERINGS + "/" + aiServiceId)
                .body(answer(order.offering()));
    }

    @GetMapping(Paths.OFFERING)
    OfferingBody getOffering(@PathVariable String aiServiceId) {
        requireAiServiceId(aiServiceId);
        return answer(offerings.get(aiServiceId));
    }

    @PutMapping(Paths.OFFERING)
    ResponseEntity<OfferingBody> alignOffering(HttpServletRequest request, @PathVariable String aiServiceId) {
        requireAiServiceId(aiServiceId);
        RequestFacts.target(request, aiServiceId);
        JsonBody body = JsonBody.of(request);
        String version = version(body);
        ObjectNode description = description(body);
        body.requireValid();
        return ResponseEntity.accepted()
                .body(answer(offerings.align(aiServiceId, version, description, RequestFacts.user(request))));
    }

    @DeleteMapping(Paths.OFFERING)
    ResponseEntity<OfferingBody> withdrawOffering(HttpServletRequest request, @PathVariable String aiServiceId) {
        requireAiServiceId(aiServiceId);
        RequestFacts.target(request, aiServiceId);
        return ResponseEntity.accepted().body(answer(offerings.withdraw(aiServiceId, RequestFacts.user(request))));
    }

    private OfferingBody answer(Offering offering) {
        return new OfferingBody(
                offering.aiServiceId(),
                offering.aiServiceVersion(),
                offering.state(),
                offering.domeOfferingId(),
                offerings.linkToDome(offering).orElse(null),
                offering.failureReason(),
                offering.attempts(),
                offering.updatedAt(),
                offering.environment());
    }

    private static void requireAiServiceId(String aiServiceId) {
        if (!TextRules.isAiServiceId(aiServiceId)) {
            throw ProblemException.badRequest(AI_SERVICE_ID, ID_REASON);
        }
    }

    private static String version(JsonBody body) {
        return body.checkedText(
                AI_SERVICE_VERSION,
                body.requiredText(AI_SERVICE_VERSION, MAX_VERSION),
                version -> !version.isEmpty(),
                "must not be empty");
    }

    private static ObjectNode description(JsonBody body) {
        return body.requiredObject("description", OfferingController::problemOf);
    }

    private static String problemOf(ObjectNode description) {
        if (description.size() > MAX_DESCRIPTION_PROPERTIES) {
            return "must have at most " + MAX_DESCRIPTION_PROPERTIES + " properties";
        }
        if (description.toString().getBytes(StandardCharsets.UTF_8).length > MAX_DESCRIPTION_BYTES) {
            return "must be at most 64 KB as JSON";
        }
        return isStorable(description) ? null : TextRules.NOT_STORABLE;
    }

    private static boolean isStorable(JsonNode node) {
        if (node.isContainer()) {
            return node.propertyStream().allMatch(entry -> TextRules.isStorable(entry.getKey()))
                    && node.valueStream().allMatch(OfferingController::isStorable);
        }
        return !node.isString() || TextRules.isStorable(node.stringValue());
    }
}
