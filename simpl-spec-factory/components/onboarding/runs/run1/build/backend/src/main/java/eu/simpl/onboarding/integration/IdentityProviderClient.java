package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/**
 * Identity Provider (decision E6): POST /participants creates the participant with the onboarding request id as
 * reference, so a repeated call returns the same participant (decision D17); DELETE /participants/{id} compensates.
 */
@Component
public class IdentityProviderClient {

    static final String DEPENDENCY = "identityProvider";

    private final RestClient client;
    private final DependencyCaller caller;

    public IdentityProviderClient(
            RestClient.Builder builder, OnboardingProperties properties, DependencyCaller caller) {
        this.client = builder.clone()
                .baseUrl(properties.integrations().identityProviderUrl())
                .requestFactory(DependencyCaller.requestFactory(DependencyCaller.READ_TIMEOUT))
                .build();
        this.caller = caller;
    }

    public UUID createParticipant(UUID onboardingRequestId, String organization, String contactEmail, String type) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("onboardingRequestId", onboardingRequestId.toString());
        body.put("organization", organization);
        body.put("contactEmail", contactEmail);
        body.put("participantType", type);
        return caller.idempotent(
                DEPENDENCY,
                () -> participantId(client.post()
                        .uri("/participants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class)));
    }

    static UUID participantId(JsonNode answer) {
        String id = answer == null ? null : Json.text(answer.get("participantId"));
        if (id == null) {
            throw new DependencyCaller.InvalidAnswerException("The Identity Provider answered no participantId");
        }
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new DependencyCaller.InvalidAnswerException(
                    "The Identity Provider answered an invalid participantId");
        }
    }

    public void deleteParticipant(UUID participantId) {
        caller.idempotent(DEPENDENCY, () -> client.delete()
                .uri("/participants/{id}", participantId)
                .retrieve()
                .toBodilessEntity());
    }
}
