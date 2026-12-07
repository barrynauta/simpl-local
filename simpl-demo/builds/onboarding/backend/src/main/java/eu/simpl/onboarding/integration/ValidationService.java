package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.domain.ExecutionStatus;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.net.ssl.SSLContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * The external validation call of a content check rule (D22): POST JSON to the rule's https URI, no redirects,
 * connect timeout 2 s, read timeout 10 s, no retry. Any answer other than 200 with a valid outcome is FAULT.
 */
@Component
public class ValidationService {

    private static final Logger LOG = LoggerFactory.getLogger(ValidationService.class);

    private final HttpClient client;

    public ValidationService(SSLContext dependencySsl) {
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER)
                .sslContext(dependencySsl)
                .build();
    }

    /** Remark of an outcome: code and message. */
    public record Remark(String code, String message) {}

    /** The outcome of one validation call. */
    public record Outcome(ExecutionStatus status, List<Remark> remarks) {}

    public Outcome validate(String uri, UUID documentId, String filename, String mimeType, byte[] content) {
        Map<String, Object> body = Map.of(
                "documentId",
                documentId.toString(),
                "filename",
                filename == null ? "" : filename,
                "mimeType",
                mimeType,
                "content",
                Base64.getEncoder().encodeToString(content));
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(uri))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("traceparent", eu.simpl.onboarding.web.TraceContext.outgoingTraceparent())
                    .POST(HttpRequest.BodyPublishers.ofByteArray(Json.bytes(body)))
                    .build();
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            return interpret(response.statusCode(), response.body());
        } catch (IOException | IllegalArgumentException e) {
            LOG.warn("Validation call failed: {}", e.getClass().getSimpleName());
            return fault("The validation service could not be reached");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return fault("The validation call was interrupted");
        }
    }

    static Outcome interpret(int status, byte[] responseBody) {
        if (status != 200) {
            return fault("The validation service answered with status " + status);
        }
        JsonNode node = Json.tryParse(responseBody);
        if (node == null || !node.isObject()) {
            return fault("The validation service gave an invalid answer");
        }
        String outcome = node.path("outcome").asString("");
        ExecutionStatus result = switch (outcome) {
            case "SUCCESS" -> ExecutionStatus.SUCCESS;
            case "REJECTED" -> ExecutionStatus.REJECTED;
            default -> null;
        };
        if (result == null) {
            return fault("The validation service gave an invalid outcome");
        }
        List<Remark> remarks = new ArrayList<>();
        for (JsonNode remark : node.path("remarks")) {
            String message = remark.path("message").asString("");
            if (!message.isEmpty()) {
                remarks.add(new Remark(remark.path("code").asString(null), message));
            }
        }
        return new Outcome(result, remarks);
    }

    private static Outcome fault(String message) {
        return new Outcome(ExecutionStatus.FAULT, List.of(new Remark("VALIDATION_FAULT", message)));
    }
}
