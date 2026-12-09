package eu.simpl.onboarding.client;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.web.Dtos.RemarkDto;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Calls to the other components: Identity Provider (createParticipant), Users and Roles / SAP (assign identity
 * attributes), the Document Validation API v1 (D22) and the eIDAS user-info endpoint (D24).
 */
@Component
public class Clients {

    private static final Logger LOG = LoggerFactory.getLogger(Clients.class);

    public record ValidationOutcome(String status, List<RemarkDto> remarks) {
    }

    public record EidasValue(String uri, String friendlyName, String value) {
    }

    private final OnboardingProperties props;
    private final Http http;
    private final ServiceToken tokens;
    private final JsonMapper json;

    public Clients(OnboardingProperties props, Http http, ServiceToken tokens, JsonMapper json) {
        this.props = props;
        this.http = http;
        this.tokens = tokens;
        this.json = json;
    }

    private String bearerOrNull() {
        try {
            return "Bearer " + tokens.onboarding();
        } catch (RuntimeException e) {
            LOG.atWarn().addKeyValue("reason", e.getClass().getSimpleName()).setCause(e).log("Service token not available");
            return null;
        }
    }

    /** IdP createParticipant (POST /tier1/v2/participants); returns the new participant id. */
    public UUID createParticipant(String organization, String applicantId, String applicantEmail, String contactEmail) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("organization", organization);
        body.put("applicantId", applicantId);
        if (applicantEmail != null) {
            body.put("applicantEmail", applicantEmail);
        }
        body.put("contactEmail", contactEmail);
        String auth = bearerOrNull();
        try {
            JsonNode answer = http.client(props.clients().identityProviderUrl()).post()
                    .uri("/tier1/v2/participants")
                    .headers(h -> {
                        if (auth != null) {
                            h.set("Authorization", auth);
                        }
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            if (answer == null || answer.get("id") == null) {
                throw new RestClientException("No participant id in the answer");
            }
            return UUID.fromString(answer.get("id").asString());
        } catch (RuntimeException e) {
            throw DependencyException.of("Identity Provider", e);
        }
    }

    /** Users and Roles: assigns the identity attributes to the new participant (D17, path is configurable). */
    public void assignIdentityAttributes(UUID participantId, List<String> codes) {
        String auth = bearerOrNull();
        try {
            http.client(props.clients().sapUrl()).put()
                    .uri(props.clients().sapAssignPath(), participantId)
                    .headers(h -> {
                        if (auth != null) {
                            h.set("Authorization", auth);
                        }
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(codes)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            throw DependencyException.of("Users and Roles service", e);
        }
    }

    /**
     * Document Validation API v1 (D22): POST {uri}/v1/validate; 204 SUCCESS; 400 with errors REJECTED with the
     * errors as remarks; anything else, a timeout or no connection FAULT.
     */
    public ValidationOutcome validate(String validationUri, String documentName, byte[] content) {
        String base = validationUri.endsWith("/") ? validationUri.substring(0, validationUri.length() - 1) : validationUri;
        Map<String, Object> body = Map.of("documentName", documentName == null ? "" : documentName,
                "documentContent", Base64.getEncoder().encodeToString(content));
        String auth;
        try {
            auth = "Bearer " + tokens.onboarding();
        } catch (RuntimeException e) {
            return fault("The service token could not be obtained");
        }
        try {
            ResponseEntity<String> answer = http.client(null, props.clients().validationTimeout()).post()
                    .uri(base + "/v1/validate")
                    .header("Authorization", auth)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON)
                    .body(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> { })
                    .toEntity(String.class);
            int status = answer.getStatusCode().value();
            if (status == 204 || status == 200) {
                return new ValidationOutcome("SUCCESS", List.of());
            }
            if (status == 400) {
                List<RemarkDto> remarks = errors(answer.getBody());
                if (!remarks.isEmpty()) {
                    return new ValidationOutcome("REJECTED", remarks);
                }
            }
            if (status == 401 || status == 403) {
                tokens.invalidate();
            }
            return fault("The validation service answered with status " + status);
        } catch (RuntimeException e) {
            return fault("The validation service is not available");
        }
    }

    private static ValidationOutcome fault(String message) {
        return new ValidationOutcome("FAULT", List.of(new RemarkDto("VALIDATION_FAULT", message, null)));
    }

    private List<RemarkDto> errors(String body) {
        List<RemarkDto> out = new ArrayList<>();
        if (body == null || body.isBlank()) {
            return out;
        }
        try {
            JsonNode errors = json.readTree(body).get("errors");
            if (errors != null && errors.isArray()) {
                for (JsonNode e : errors) {
                    String code = e.hasNonNull("code") ? e.get("code").asString() : null;
                    String message = e.hasNonNull("message") ? e.get("message").asString() : "Validation failed";
                    out.add(new RemarkDto(code, message, null));
                }
            }
        } catch (RuntimeException ignored) {
            // not JSON: no remarks, so FAULT
        }
        return out;
    }

    /**
     * eIDAS user-info (D24): GET with the user's own token; the answer carries the eIDAS attributes in
     * 'smssp_response' (an object, a JSON string or base64 JSON; a list or a map of attributes).
     */
    public List<EidasValue> eidasAttributes(String userToken) {
        JsonNode answer;
        try {
            answer = http.client(null).get().uri(props.clients().eidasUserinfoUrl())
                    .header("Authorization", "Bearer " + userToken)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RuntimeException e) {
            throw DependencyException.of("eIDAS attribute provider", e);
        }
        if (answer == null) {
            return List.of();
        }
        JsonNode node = answer.has("smssp_response") ? answer.get("smssp_response") : answer;
        node = unwrap(node);
        List<EidasValue> out = new ArrayList<>();
        collect(node, out);
        return out;
    }

    private JsonNode unwrap(JsonNode node) {
        if (node != null && node.isString()) {
            String s = node.asString().trim();
            try {
                return unwrap(json.readTree(s));
            } catch (RuntimeException notJson) {
                try {
                    return unwrap(json.readTree(new String(Base64.getDecoder().decode(s),
                            java.nio.charset.StandardCharsets.UTF_8)));
                } catch (RuntimeException notBase64) {
                    return null;
                }
            }
        }
        if (node != null && node.isObject()) {
            for (String key : List.of("attributes", "attributeList", "eidasAttributes")) {
                if (node.has(key)) {
                    return unwrap(node.get(key));
                }
            }
        }
        return node;
    }

    private static void collect(JsonNode node, List<EidasValue> out) {
        if (node == null) {
            return;
        }
        if (node.isArray()) {
            for (JsonNode a : node) {
                if (a.isObject()) {
                    String uri = first(a, "uri", "name", "nameUri", "attributeUri");
                    String friendly = first(a, "friendlyName", "friendly_name");
                    String value = value(a.has("value") ? a.get("value") : a.get("values"));
                    out.add(new EidasValue(uri, friendly, value));
                }
            }
        } else if (node.isObject()) {
            for (Map.Entry<String, JsonNode> e : node.properties()) {
                out.add(new EidasValue(e.getKey(), null, value(e.getValue())));
            }
        }
    }

    private static String first(JsonNode n, String... keys) {
        for (String k : keys) {
            if (n.hasNonNull(k) && n.get(k).isString()) {
                return n.get(k).asString();
            }
        }
        return null;
    }

    /** D24: a multi-valued attribute gives its first value. */
    private static String value(JsonNode v) {
        if (v == null || v.isNull()) {
            return null;
        }
        if (v.isArray()) {
            return v.isEmpty() ? null : value(v.get(0));
        }
        if (v.isObject()) {
            if (v.has("value")) {
                return value(v.get("value"));
            }
            return v.toString();
        }
        return v.asString();
    }
}
