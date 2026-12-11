package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RemarkDto;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Document Validation API v1 (D22): POST {validationUri}/v1/validate with a client-credentials token. Only 204 is
 * SUCCESS; 400 with errors is REJECTED; every other answer, a 200 too, or a timeout is FAULT (REG-020).
 */
@Component
public class ValidatorClient {

    private static final Logger LOG = LoggerFactory.getLogger(ValidatorClient.class);

    private final RestClient client;
    private final KeycloakClient keycloak;
    private final List<String> allowed;

    public record Result(ExecutionStatus status, List<RemarkDto> remarks) {}

    public ValidatorClient(RestClient.Builder builder, OnboardingProperties props, KeycloakClient keycloak) {
        var d = props.dependencies();
        this.client = Http.client(builder, null, d.connectTimeout(), d.validatorReadTimeout());
        this.keycloak = keycloak;
        this.allowed = d.validatorAllowedPrefixes().stream()
                .map(String::trim)
                .filter(x -> !x.isEmpty())
                .toList();
    }

    /** The validation URI is a client-given target (OWA-API7): http or https only, and inside the allow list. */
    boolean isAllowed(String validationUri) {
        if (validationUri == null) {
            return false;
        }
        java.net.URI u;
        try {
            u = java.net.URI.create(validationUri.trim());
        } catch (IllegalArgumentException e) {
            return false;
        }
        String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase(java.util.Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https") || u.getHost() == null || u.getUserInfo() != null) {
            return false;
        }
        return allowed.isEmpty() || allowed.stream().anyMatch(validationUri.trim()::startsWith);
    }

    public Result validate(String validationUri, String ruleName, String documentName, byte[] content) {
        if (!isAllowed(validationUri)) {
            LOG.warn("Validation URI of rule '{}' is not an allowed target", ruleName);
            return fault(ruleName, "The validation service address is not allowed");
        }
        String token;
        try {
            token = keycloak.serviceToken();
        } catch (RuntimeException e) {
            LOG.warn("No service token for the document validator: {}", e.getMessage());
            return fault(ruleName, "The validation service could not be authenticated");
        }
        String uri = join(validationUri);
        Map<String, String> body = Map.of(
                "documentName",
                documentName == null ? "" : documentName,
                "documentContent",
                Base64.getEncoder().encodeToString(content == null ? new byte[0] : content));
        try {
            ResponseEntity<Void> answer = client.post()
                    .uri(uri)
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            if (answer.getStatusCode().value() == 204) {
                return new Result(ExecutionStatus.SUCCESS, List.of());
            }
            return fault(
                    ruleName,
                    "The validation service answered with status "
                            + answer.getStatusCode().value());
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 400) {
                List<RemarkDto> remarks = errors(e, ruleName);
                if (!remarks.isEmpty()) {
                    return new Result(ExecutionStatus.REJECTED, remarks);
                }
            }
            return fault(
                    ruleName,
                    "The validation service answered with status "
                            + e.getStatusCode().value());
        } catch (RuntimeException e) {
            LOG.warn("Document validator not reachable: {}", e.getClass().getSimpleName());
            return fault(ruleName, "The validation service is not available");
        }
    }

    private static String join(String base) {
        if (base == null) {
            throw new IllegalArgumentException("no validation uri");
        }
        String b = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        return b + "/v1/validate";
    }

    private static List<RemarkDto> errors(RestClientResponseException e, String ruleName) {
        List<RemarkDto> out = new ArrayList<>();
        try {
            Map<?, ?> body = e.getResponseBodyAs(Map.class);
            if (body != null && body.get("errors") instanceof List<?> list) {
                for (Object o : list) {
                    if (o instanceof Map<?, ?> m) {
                        Object message = m.get("message");
                        Object code = m.get("code");
                        out.add(new RemarkDto(
                                code == null ? null : code.toString(),
                                message == null ? "Document rejected" : message.toString(),
                                ruleName));
                    }
                }
            }
        } catch (RuntimeException ignored) {
            return List.of();
        }
        return out;
    }

    private static Result fault(String ruleName, String message) {
        return new Result(ExecutionStatus.FAULT, List.of(new RemarkDto("FAULT", message, ruleName)));
    }
}
