package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/**
 * Security Attributes Provider (decision E6): the catalogue of identity attribute codes, and the assignment of
 * attributes to a participant at approval (decision D17).
 */
@Component
public class SecurityAttributesClient {

    static final String DEPENDENCY = "securityAttributesProvider";

    private final RestClient client;
    private final DependencyCaller caller;

    public SecurityAttributesClient(
            RestClient.Builder builder, OnboardingProperties properties, DependencyCaller caller) {
        this.client = builder.clone()
                .baseUrl(properties.integrations().securityAttributesProviderUrl())
                .requestFactory(DependencyCaller.requestFactory(DependencyCaller.READ_TIMEOUT))
                .build();
        this.caller = caller;
    }

    public Set<String> catalogueCodes() {
        return caller.idempotent(
                DEPENDENCY,
                () -> codes(client.get().uri("/identityAttributes").retrieve().body(JsonNode.class)));
    }

    static Set<String> codes(JsonNode answer) {
        JsonNode items = Json.array(answer, "content", "identityAttributes", "items");
        if (items == null) {
            throw new DependencyCaller.InvalidAnswerException("The catalogue answer has no list");
        }
        Set<String> codes = new LinkedHashSet<>();
        for (JsonNode item : items) {
            String code = item.isObject() ? Json.text(item.get("code")) : Json.text(item);
            if (code != null) {
                codes.add(code);
            }
        }
        return codes;
    }

    public void assign(UUID participantId, List<String> codes) {
        List<Map<String, String>> body =
                codes.stream().map(c -> Map.of("code", c)).toList();
        caller.idempotent(DEPENDENCY, () -> client.put()
                .uri("/participants/{id}/identityAttributes", participantId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity());
    }
}
