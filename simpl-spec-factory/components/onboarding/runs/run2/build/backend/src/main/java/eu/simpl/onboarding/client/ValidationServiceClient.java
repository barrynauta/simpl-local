package eu.simpl.onboarding.client;

import eu.simpl.onboarding.domain.Enums.ExecutionStatus;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The external validation service of a content check rule (D22): POST {documentId, filename, mimeType, content}
 * to the validationUri; 200 {outcome: SUCCESS or REJECTED, remarks: [{code, message}]} sets the outcome, anything
 * else (other status, timeout, invalid body) is FAULT. No retry, no redirects, read timeout 10 s.
 */
@Component
public class ValidationServiceClient {

    private static final Logger LOG = LoggerFactory.getLogger(ValidationServiceClient.class);
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    public record Remark(String code, String message) {
    }

    public record Answer(ExecutionStatus status, List<Remark> remarks) {
        static Answer fault(String message) {
            return new Answer(ExecutionStatus.FAULT, List.of(new Remark("VALIDATION_SERVICE_FAULT", message)));
        }
    }

    private final RestClient rest;

    public ValidationServiceClient(@Qualifier("validationRestClient") RestClient rest) {
        this.rest = rest;
    }

    public Answer validate(String uri, UUID documentId, String filename, String mimeType, byte[] content) {
        Map<String, Object> payload = Map.of("documentId", documentId.toString(),
                "filename", filename == null ? "" : filename,
                "mimeType", mimeType == null ? "" : mimeType,
                "content", Base64.getEncoder().encodeToString(content));
        ResponseEntity<byte[]> response;
        try {
            response = rest.post().uri(java.net.URI.create(uri))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .onStatus(s -> true, (req, res) -> { })
                    .toEntity(byte[].class);
        } catch (RuntimeException e) {
            LOG.warn("validation service call failed: {}", e.getClass().getSimpleName());
            return Answer.fault(Dependencies.isTimeout(e) ? "The validation service did not answer in time"
                    : "The validation service is not reachable");
        }
        if (response.getStatusCode().value() != 200 || response.getBody() == null) {
            return Answer.fault("The validation service answered with status " + response.getStatusCode().value());
        }
        return parse(response.getBody());
    }

    static Answer parse(byte[] body) {
        try {
            JsonNode json = MAPPER.readTree(body);
            String outcome = json.path("outcome").isString() ? json.path("outcome").asString() : "";
            ExecutionStatus status = switch (outcome) {
                case "SUCCESS" -> ExecutionStatus.SUCCESS;
                case "REJECTED" -> ExecutionStatus.REJECTED;
                default -> null;
            };
            if (status == null) {
                return Answer.fault("The validation service gave an invalid answer");
            }
            List<Remark> remarks = new ArrayList<>();
            JsonNode list = json.path("remarks");
            if (list.isArray()) {
                for (JsonNode r : list) {
                    String message = r.path("message").isString() ? r.path("message").asString() : "";
                    String code = r.path("code").isString() ? r.path("code").asString() : null;
                    remarks.add(new Remark(code, message));
                }
            } else if (!list.isMissingNode() && !list.isNull()) {
                return Answer.fault("The validation service gave an invalid answer");
            }
            return new Answer(status, remarks);
        } catch (RuntimeException e) {
            return Answer.fault("The validation service gave an invalid answer");
        }
    }
}
