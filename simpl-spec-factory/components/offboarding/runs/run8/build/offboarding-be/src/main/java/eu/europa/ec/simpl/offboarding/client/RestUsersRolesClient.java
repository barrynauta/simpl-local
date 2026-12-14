package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.TextSanitizer;
import java.net.URI;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpMethod;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** Users and Roles over HTTP with the service's own token, scope user:disable (I13, AD-21, A27). */
public class RestUsersRolesClient implements UsersRolesClient {

    static final String OPERATOR_HEADER = "X-Simpl-Operator-Id";

    private final String baseUrl;
    private final NeighbourHttp http;
    private final RetryPolicy retry;
    private final TokenService tokens;

    public RestUsersRolesClient(String baseUrl, NeighbourHttp http, RetryPolicy retry, TokenService tokens) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = http;
        this.retry = retry;
        this.tokens = tokens;
    }

    @Override
    public Optional<ObjectNode> user(UUID userId, String operatorId, Deadline deadline) {
        String token = tokens.serviceToken("user:disable");
        HttpAnswer answer = retry.execute(
                t -> http.send(HttpMethod.GET, uri(userId), token, headers(operatorId), null, t), deadline);
        if (answer.status() == 404) {
            return Optional.empty();
        }
        if (answer.status() != 200) {
            throw new NeighbourUnavailableException("getUserById answered " + answer.status());
        }
        JsonNode node = JsonAnswers.parse(answer.body());
        JsonNode enabled = node.get("enabled");
        if (enabled == null || !enabled.isBoolean()) {
            throw new NeighbourUnavailableException("The user has no enabled flag");
        }
        return Optional.of((ObjectNode) node);
    }

    @Override
    public boolean disable(UUID userId, ObjectNode userAsRead, String operatorId, Deadline deadline) {
        ObjectNode body = userAsRead.deepCopy();
        body.remove("federated");
        body.put("enabled", false);
        String json = JsonAnswers.MAPPER.writeValueAsString(body);
        String token = tokens.serviceToken("user:disable");
        try {
            HttpAnswer answer = retry.execute(
                    t -> http.send(HttpMethod.PUT, uri(userId), token, headers(operatorId), json, t), deadline);
            return answer.ok();
        } catch (NeighbourUnavailableException e) {
            return false;
        }
    }

    private URI uri(UUID userId) {
        return UriComponentsBuilder.fromUriString(baseUrl + "/users/{id}")
                .buildAndExpand(userId)
                .toUri();
    }

    private static Map<String, String> headers(String operatorId) {
        return Map.of(OPERATOR_HEADER, TextSanitizer.placeholder(operatorId));
    }
}
