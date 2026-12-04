package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/**
 * Users and Roles: GET /roleRequests?userId= (decision E6). A caller with a pending role request may not create an
 * onboarding request (decision D14, SIMPL-21602/AC8). An entry counts as pending unless it carries a status other
 * than PENDING (see BUILD-LOG: the answer format is not specified).
 */
@Component
public class UsersRolesClient {

    static final String DEPENDENCY = "usersRoles";

    private final RestClient client;
    private final DependencyCaller caller;

    public UsersRolesClient(RestClient.Builder builder, OnboardingProperties properties, DependencyCaller caller) {
        this.client = builder.clone()
                .baseUrl(properties.integrations().usersRolesUrl())
                .requestFactory(DependencyCaller.requestFactory(DependencyCaller.READ_TIMEOUT))
                .build();
        this.caller = caller;
    }

    public boolean hasPendingRoleRequest(String userId) {
        return caller.idempotent(
                DEPENDENCY,
                () -> isPending(client.get()
                        .uri(b -> b.path("/roleRequests")
                                .queryParam("userId", userId)
                                .build())
                        .retrieve()
                        .body(JsonNode.class)));
    }

    static boolean isPending(JsonNode answer) {
        JsonNode items = Json.array(answer, "content", "roleRequests", "items");
        if (items == null) {
            if (answer == null || answer.isNull() || answer.isMissingNode()) {
                return false;
            }
            throw new DependencyCaller.InvalidAnswerException("Users and Roles answered an unexpected body");
        }
        for (JsonNode item : items) {
            String status = item.isObject() ? Json.text(item.get("status")) : null;
            if (status == null || "PENDING".equals(status.toUpperCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
