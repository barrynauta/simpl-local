package eu.europa.ec.simpl.offboarding.client;

import static eu.europa.ec.simpl.offboarding.client.HttpJson.AUTHORIZATION;
import static eu.europa.ec.simpl.offboarding.client.HttpJson.bearer;
import static eu.europa.ec.simpl.offboarding.client.HttpJson.malformed;

import eu.europa.ec.simpl.offboarding.service.Deadline;
import eu.europa.ec.simpl.offboarding.service.NeighbourException;
import eu.europa.ec.simpl.offboarding.service.Ports;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Catalogue (I8), Onboarding (I14) and Users and Roles (I13) of the governance authority agent. */
public class GaNeighboursClient implements Ports.Catalogue, Ports.Onboarding, Ports.UsersRoles {
    static final String OPERATOR_HEADER = "X-Simpl-Operator-Id";
    private final RestClient catalogue;
    private final RestClient onboarding;
    private final RestClient usersRoles;
    private final ServiceTokens tokens;
    private final TimeBox timeBox;
    private final int maxBytes;

    public GaNeighboursClient(
            RestClient catalogue,
            RestClient onboarding,
            RestClient usersRoles,
            ServiceTokens tokens,
            TimeBox timeBox,
            int maxBytes) {
        this.catalogue = catalogue;
        this.onboarding = onboarding;
        this.usersRoles = usersRoles;
        this.tokens = tokens;
        this.timeBox = timeBox;
        this.maxBytes = maxBytes;
    }

    @Override
    public int activeResourceDescriptions(UUID participantId, Deadline deadline) {
        String what = "getActiveResourceDescriptionSummary";
        JsonNode body = timeBox.call(
                deadline,
                what,
                () -> HttpJson.exchange(what, maxBytes, () -> catalogue
                        .get()
                        .uri("/participants/{id}/activeResourceDescriptionSummary", participantId)
                        .header(AUTHORIZATION, bearer(tokens.token(ServiceTokens.RESOURCE_DESCRIPTION_READ)))));
        return Summaries.activeResourceDescriptions(body, what);
    }

    @Override
    public List<String> tier1UserIds(UUID participantId, Deadline deadline) {
        String what = "getParticipantTier1Users";
        JsonNode body = timeBox.call(
                deadline,
                what,
                () -> HttpJson.exchange(what, maxBytes, () -> onboarding
                        .get()
                        .uri("/participants/{id}/tier1Users", participantId)
                        .header(AUTHORIZATION, bearer(tokens.token(ServiceTokens.TIER1_USERS_READ)))));
        JsonNode ids = body == null ? null : body.get("userIds");
        if (ids == null || !ids.isArray()) {
            throw malformed(what);
        }
        List<String> userIds = new ArrayList<>();
        for (JsonNode id : ids) {
            if (!id.isString() || id.asString().isBlank()) {
                throw malformed(what);
            }
            userIds.add(id.asString());
        }
        return userIds;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Optional<Map<String, Object>> getUser(String userId, String operatorId, Deadline deadline) {
        String what = "getUserById";
        try {
            JsonNode body = timeBox.call(
                    deadline,
                    what,
                    () -> HttpJson.exchange(what, maxBytes, () -> usersRoles
                            .get()
                            .uri("/users/{id}", userId)
                            .header(AUTHORIZATION, bearer(tokens.token(ServiceTokens.USER_DISABLE)))
                            .header(OPERATOR_HEADER, operatorId)));
            if (body == null || !body.isObject()) {
                throw malformed(what);
            }
            return Optional.of(HttpJson.JSON.convertValue(body, Map.class));
        } catch (NeighbourException e) {
            if (e.kind() == NeighbourException.Kind.NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public void putUser(String userId, Map<String, Object> user, String operatorId, Deadline deadline) {
        String what = "updateUserById";
        timeBox.call(
                deadline,
                what,
                () -> HttpJson.exchange(what, maxBytes, () -> usersRoles
                        .put()
                        .uri("/users/{id}", userId)
                        .header(AUTHORIZATION, bearer(tokens.token(ServiceTokens.USER_DISABLE)))
                        .header(OPERATOR_HEADER, operatorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(user)));
    }
}
