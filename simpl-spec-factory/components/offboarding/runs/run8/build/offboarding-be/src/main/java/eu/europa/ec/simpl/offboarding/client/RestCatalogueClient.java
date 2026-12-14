package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpMethod;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

/** The Catalogue count over HTTP (I8), with the agent time limits and retries (A22, M6). */
public class RestCatalogueClient implements CatalogueClient {

    private static final Set<String> FIELDS = Set.of("participantId", "active", "countedAt");

    private final String baseUrl;
    private final NeighbourHttp http;
    private final RetryPolicy retry;
    private final TokenService tokens;

    public RestCatalogueClient(String baseUrl, NeighbourHttp http, RetryPolicy retry, TokenService tokens) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = http;
        this.retry = retry;
        this.tokens = tokens;
    }

    @Override
    public Integer activeResourceDescriptions(UUID participantId, Deadline deadline) {
        try {
            URI uri = UriComponentsBuilder.fromUriString(
                            baseUrl + "/participants/{id}/activeResourceDescriptionSummary")
                    .buildAndExpand(participantId)
                    .toUri();
            String token = tokens.serviceToken("resourceDescription:read");
            HttpAnswer answer = retry.execute(t -> http.send(HttpMethod.GET, uri, token, Map.of(), null, t), deadline);
            if (answer.status() != 200) {
                return null;
            }
            JsonNode node = JsonAnswers.parse(answer.body());
            boolean valid = JsonAnswers.onlyFields(node, FIELDS)
                    && JsonAnswers.uuid(node.get("participantId"))
                    && JsonAnswers.nonNegativeInt(node, "active")
                    && JsonAnswers.dateTime(node, "countedAt");
            return valid ? node.get("active").asInt() : null;
        } catch (NeighbourUnavailableException e) {
            return null;
        }
    }
}
