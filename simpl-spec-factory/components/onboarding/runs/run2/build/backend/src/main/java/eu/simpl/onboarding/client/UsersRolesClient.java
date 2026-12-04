package eu.simpl.onboarding.client;

import eu.simpl.onboarding.client.Dependencies.Dependency;
import eu.simpl.onboarding.config.OnboardingProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Users and Roles: does the caller have a pending role request (D14, SIMPL-21602/AC8)? */
@Component
public class UsersRolesClient {

    private final RestClient rest;
    private final Dependencies deps;
    private final String base;

    public UsersRolesClient(@Qualifier("dependencyRestClient") RestClient rest, Dependencies deps,
                            OnboardingProperties props) {
        this.rest = rest;
        this.deps = deps;
        this.base = props.endpoints().usersRoles();
    }

    /**
     * True when GET /roleRequests?userId= lists a request that is pending: an item without a status, or with
     * status PENDING (any case). An empty list means none.
     */
    public boolean hasPendingRoleRequest(String userId) {
        JsonNode answer = deps.idempotent(Dependency.USERS_ROLES, () -> rest.get()
                .uri(base + "/roleRequests?userId={id}", userId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class));
        JsonNode items = answer != null && answer.isObject() && answer.has("content") ? answer.get("content")
                : answer;
        if (items == null || !items.isArray()) {
            throw Dependencies.unusable(Dependency.USERS_ROLES);
        }
        for (JsonNode item : items) {
            JsonNode status = item.path("status");
            if (!status.isString() || "PENDING".equalsIgnoreCase(status.asString())) {
                return true;
            }
        }
        return false;
    }
}
