package eu.simpl.onboarding.evaluation;

import eu.simpl.onboarding.api.Dtos.RemarkDto;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.RuleExecutionStatus;
import eu.simpl.onboarding.domain.ValidationUriPolicy;
import eu.simpl.onboarding.integration.DependencyCaller;
import eu.simpl.onboarding.integration.Json;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The external validation service of content check rules (decision D22): POST to validationUri with
 * {documentId, filename, mimeType, content}, no redirects, connect timeout 2 s, read timeout 10 s, no retry. A 200
 * answer with outcome SUCCESS or REJECTED sets the outcome; anything else is FAULT. The allow list is checked again
 * at call time.
 */
@Component
public class ValidationServiceClient {

    static final Duration READ_TIMEOUT = Duration.ofSeconds(10);

    /** Outcome of one call. */
    public record Result(RuleExecutionStatus status, List<RemarkDto> remarks) {}

    private final RestClient client;
    private final OnboardingProperties properties;
    private final JsonMapper mapper;

    public ValidationServiceClient(RestClient.Builder builder, OnboardingProperties properties, JsonMapper mapper) {
        this.client = builder.clone()
                .requestFactory(DependencyCaller.requestFactory(READ_TIMEOUT))
                .build();
        this.properties = properties;
        this.mapper = mapper;
    }

    public Result validate(
            String validationUri, String ruleName, UUID documentId, String filename, String mimeType, byte[] content) {
        if (!ValidationUriPolicy.isAllowed(validationUri, properties.allowedValidationHosts())) {
            return fault(ruleName, "VALIDATION_URI_NOT_ALLOWED", "The validation service is not on the allow list");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("documentId", documentId.toString());
        body.put("filename", filename);
        body.put("mimeType", mimeType);
        body.put("content", Base64.getEncoder().encodeToString(content));
        try {
            String answer = client.post()
                    .uri(target(validationUri))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((request, response) -> {
                        if (response.getStatusCode().value() != 200) {
                            return null;
                        }
                        return new String(
                                response.getBody().readNBytes(1024 * 1024), java.nio.charset.StandardCharsets.UTF_8);
                    });
            return interpret(answer, ruleName);
        } catch (RuntimeException e) {
            return fault(ruleName, "VALIDATION_SERVICE_FAILED", "The validation service could not be reached");
        }
    }

    /**
     * Routes an allow-listed host to a configured base URL (test environments only, ONBOARDING_VALIDATION_TARGET_OVERRIDES).
     *
     * @param validationUri the rule's URI
     * @return the URI actually called
     */
    URI target(String validationUri) {
        URI uri = URI.create(validationUri);
        String override = properties.validationOverrides().get(uri.getHost().toLowerCase(Locale.ROOT));
        if (override == null) {
            return uri;
        }
        String path = uri.getRawPath() == null ? "" : uri.getRawPath();
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        return URI.create(override.replaceAll("/+$", "") + path + query);
    }

    Result interpret(String answer, String ruleName) {
        if (answer == null) {
            return fault(ruleName, "VALIDATION_SERVICE_ERROR", "The validation service did not answer 200");
        }
        JsonNode node;
        try {
            node = mapper.readTree(answer);
        } catch (RuntimeException e) {
            return fault(ruleName, "VALIDATION_SERVICE_INVALID_ANSWER", "The validation service answer is not JSON");
        }
        String outcome = node != null && node.isObject() ? Json.text(node.get("outcome")) : null;
        RuleExecutionStatus status;
        if ("SUCCESS".equals(outcome)) {
            status = RuleExecutionStatus.SUCCESS;
        } else if ("REJECTED".equals(outcome)) {
            status = RuleExecutionStatus.REJECTED;
        } else {
            return fault(ruleName, "VALIDATION_SERVICE_INVALID_ANSWER", "The validation service answer has no outcome");
        }
        return new Result(status, remarks(node.get("remarks"), ruleName));
    }

    private static List<RemarkDto> remarks(JsonNode list, String ruleName) {
        List<RemarkDto> remarks = new ArrayList<>();
        if (list == null || !list.isArray()) {
            return remarks;
        }
        for (JsonNode item : list) {
            if (item.isObject() && remarks.size() < 100) {
                String message = Json.text(item.get("message"));
                remarks.add(new RemarkDto(
                        truncate(Json.text(item.get("code"))), truncate(message == null ? "" : message), ruleName));
            }
        }
        return remarks;
    }

    private static String truncate(String value) {
        return value == null || value.length() <= 1000 ? value : value.substring(0, 1000);
    }

    static Result fault(String ruleName, String code, String message) {
        return new Result(RuleExecutionStatus.FAULT, List.of(new RemarkDto(code, message, ruleName)));
    }
}
