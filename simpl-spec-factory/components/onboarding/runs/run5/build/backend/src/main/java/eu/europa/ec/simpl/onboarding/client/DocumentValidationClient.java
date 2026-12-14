package eu.europa.ec.simpl.onboarding.client;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Document Validation API v1 (D22 as settled): POST {validationUri}/v1/validate with {documentName, documentContent}
 * and a client-credentials Bearer token of onboarding-sa. 204 = SUCCESS; 400 with errors = REJECTED; anything else
 * (including a timeout) = FAULT.
 */
@Component
public class DocumentValidationClient {

    private static final Logger LOG = LoggerFactory.getLogger(DocumentValidationClient.class);

    public enum Outcome {
        SUCCESS,
        REJECTED,
        FAULT
    }

    public record Remark(String code, String message) {}

    public record Result(Outcome outcome, List<Remark> remarks) {}

    private final RestClient restClient;
    private final ServiceAuth auth;
    private final ObjectMapper mapper;

    public DocumentValidationClient(RestClient validationRestClient, ServiceAuth auth, ObjectMapper mapper) {
        this.restClient = validationRestClient;
        this.auth = auth;
        this.mapper = mapper;
    }

    public Result validate(String validationUri, String documentName, byte[] content) {
        String token;
        try {
            token = auth.serviceToken();
        } catch (RuntimeException e) {
            LOG.warn("No service account token for the validation call: {}", e.getMessage());
            return new Result(Outcome.FAULT, List.of(new Remark("FAULT", "Validation service token not available")));
        }
        String uri = stripSlash(validationUri) + "/v1/validate";
        Map<String, String> body = Map.of(
                "documentName",
                documentName == null ? "" : documentName,
                "documentContent",
                Base64.getEncoder().encodeToString(content == null ? new byte[0] : content));
        try {
            return restClient
                    .post()
                    .uri(uri)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((req, res) ->
                            interpret(res.getStatusCode(), res.getBody().readAllBytes()));
        } catch (RuntimeException e) {
            LOG.warn(
                    "Validation call to {} failed: {}",
                    validationUri,
                    e.getClass().getSimpleName());
            return new Result(Outcome.FAULT, List.of(new Remark("FAULT", "Validation service not reachable")));
        }
    }

    Result interpret(HttpStatusCode status, byte[] body) {
        if (status.value() == 204 || status.value() == 200 && (body == null || body.length == 0)) {
            return new Result(Outcome.SUCCESS, List.of());
        }
        if (status.value() == 400 && body != null && body.length > 0) {
            try {
                JsonNode node = mapper.readTree(body);
                JsonNode errors = node.path("errors");
                if (errors.isArray() && !errors.isEmpty()) {
                    List<Remark> remarks = new ArrayList<>();
                    for (JsonNode e : errors) {
                        remarks.add(new Remark(
                                e.path("code").asString(null), e.path("message").asString("Document rejected")));
                    }
                    return new Result(Outcome.REJECTED, remarks);
                }
            } catch (RuntimeException e) {
                // invalid body: FAULT below
            }
        }
        return new Result(Outcome.FAULT, List.of(new Remark("FAULT", "Validation service answered " + status.value())));
    }

    private static String stripSlash(String uri) {
        String u = uri == null ? "" : uri.trim();
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        return u;
    }
}
