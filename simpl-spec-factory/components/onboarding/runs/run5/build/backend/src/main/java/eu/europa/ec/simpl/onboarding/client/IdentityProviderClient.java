package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Identity Provider tier 1 v2 (consumed API): createParticipant at approval (D17). */
@Component
public class IdentityProviderClient {

    static final String NAME = "Identity Provider";

    private final RestClient restClient;
    private final String baseUrl;
    private final ServiceAuth auth;

    public IdentityProviderClient(RestClient dependencyRestClient, OnboardingProperties properties, ServiceAuth auth) {
        this.restClient = dependencyRestClient;
        this.baseUrl = properties.dependencies().identityProviderUrl();
        this.auth = auth;
    }

    /** POST /tier1/v2/participants; returns the new participant id. */
    public UUID createParticipant(
            String organization, String applicantEmail, String applicantId, String contactEmail, String callerToken) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("organization", organization);
        body.put("applicantEmail", applicantEmail);
        body.put("applicantId", applicantId);
        body.put("contactEmail", contactEmail);
        body.put("isAuthority", false);
        String bearer = auth.bearer(callerToken);
        JsonNode answer = DependencyCalls.call(
                NAME,
                () -> restClient
                        .post()
                        .uri(baseUrl + "/tier1/v2/participants")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class));
        String id = answer == null ? null : answer.path("id").asString(null);
        if (id == null) {
            id = answer == null ? null : answer.path("participantId").asString(null);
        }
        try {
            return UUID.fromString(id);
        } catch (RuntimeException e) {
            throw new DependencyException(NAME, HttpStatus.BAD_GATEWAY, NAME + " gave no participant id", e);
        }
    }
}
