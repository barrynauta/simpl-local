package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpMethod;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

/** Onboarding getParticipantTier1Users over HTTP (I14, D105). */
public class RestOnboardingClient implements OnboardingClient {

    private static final Set<String> RECORDED_BY = Set.of("ONBOARDING", "BACKFILL");
    private static final int MAX_USERS = 100;

    private final String baseUrl;
    private final NeighbourHttp http;
    private final RetryPolicy retry;
    private final TokenService tokens;

    public RestOnboardingClient(String baseUrl, NeighbourHttp http, RetryPolicy retry, TokenService tokens) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = http;
        this.retry = retry;
        this.tokens = tokens;
    }

    @Override
    public List<UUID> tier1Users(UUID participantId, Deadline deadline) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl + "/participants/{id}/tier1Users")
                .buildAndExpand(participantId)
                .toUri();
        String token = tokens.serviceToken("tier1Users:read");
        HttpAnswer answer = retry.execute(t -> http.send(HttpMethod.GET, uri, token, Map.of(), null, t), deadline);
        if (answer.status() != 200) {
            throw new NeighbourUnavailableException("getParticipantTier1Users answered " + answer.status());
        }
        JsonNode node = JsonAnswers.parse(answer.body());
        JsonNode ids = node.get("userIds");
        if (ids == null
                || !ids.isArray()
                || ids.size() > MAX_USERS
                || !RECORDED_BY.contains(JsonAnswers.text(node, "recordedBy"))) {
            throw new NeighbourUnavailableException("The recorded Tier 1 users are not valid");
        }
        List<UUID> users = new ArrayList<>();
        for (JsonNode id : ids) {
            if (!JsonAnswers.uuid(id)) {
                throw new NeighbourUnavailableException("A recorded Tier 1 user id is not a UUID");
            }
            UUID user = UUID.fromString(id.asString());
            if (!users.contains(user)) {
                users.add(user);
            }
        }
        return users;
    }
}
