package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.observability.Json;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The Tier 1 accounts of a participant (AD-21, M1, A27): the user ids Onboarding recorded (I14,
 * getParticipantTier1Users, scope tier1Users:read) and their disabling through Users and Roles (I13,
 * getUserById then updateUserById with the user as read and enabled false, scope user:disable, the operator's
 * user id in X-Simpl-Operator-Id).
 */
@Component
public class AccountClients {

    public static final String OPERATOR_HEADER = "X-Simpl-Operator-Id";

    private final NeighbourHttp http;
    private final TokenService tokens;
    private final OffboardingProperties props;

    public AccountClients(NeighbourHttp http, TokenService tokens, OffboardingProperties props) {
        this.http = http;
        this.tokens = tokens;
        this.props = props;
    }

    /** What happened to one account. */
    public enum Disable { DISABLED, ALREADY_DONE, FAILED }

    /** The recorded Tier 1 user ids; empty when the read failed (D105). */
    public Optional<List<String>> recordedUserIds(UUID participantId, Deadline deadline) {
        Optional<String> token = tokens.serviceToken("tier1Users:read", deadline);
        if (token.isEmpty()) {
            return Optional.empty();
        }
        URI uri = URI.create(props.onboardingBaseUrl() + "/participants/" + participantId + "/tier1Users");
        NeighbourHttp.Reply reply = http.send(NeighbourHttp.Call.get(uri, token.get()), deadline, NeighbourHttp.WRITE_RETRY);
        JsonNode node = reply.status() == 200 ? Json.parse(reply.body()) : null;
        if (node == null || !node.isObject() || !node.path("userIds").isArray()) {
            return Optional.empty();
        }
        List<String> ids = new ArrayList<>();
        for (JsonNode id : node.path("userIds")) {
            if (!id.isString()) {
                return Optional.empty();
            }
            if (!ids.contains(id.asString())) {
                ids.add(id.asString());
            }
        }
        return Optional.of(ids);
    }

    /** Disables one account: read, then write back whole with enabled false; a disabled or unknown user is done. */
    public Disable disable(String userId, String operatorId, Deadline deadline) {
        Optional<String> token = tokens.serviceToken("user:disable", deadline);
        if (token.isEmpty()) {
            return Disable.FAILED;
        }
        URI uri = URI.create(props.usersrolesBaseUrl() + "/users/" + java.net.URLEncoder.encode(userId, java.nio.charset.StandardCharsets.UTF_8));
        Map<String, String> headers = Map.of(OPERATOR_HEADER, operatorId);
        NeighbourHttp.Reply read = http.send(new NeighbourHttp.Call("GET", uri, token.get(), null, headers, null), deadline, NeighbourHttp.WRITE_RETRY);
        if (read.status() == 404) {
            return Disable.ALREADY_DONE;
        }
        JsonNode user = read.status() == 200 ? Json.parse(read.body()) : null;
        if (!(user instanceof ObjectNode object)) {
            return Disable.FAILED;
        }
        if (object.path("enabled").isBoolean() && !object.path("enabled").asBoolean()) {
            return Disable.ALREADY_DONE;
        }
        object.remove("federated");
        object.put("enabled", false);
        NeighbourHttp.Call put = new NeighbourHttp.Call("PUT", uri, token.get(), Json.write(object), headers, null);
        NeighbourHttp.Reply written = http.send(put, deadline, NeighbourHttp.WRITE_RETRY);
        if (written.status() == 404) {
            return Disable.ALREADY_DONE;
        }
        return written.ok() ? Disable.DISABLED : Disable.FAILED;
    }
}
