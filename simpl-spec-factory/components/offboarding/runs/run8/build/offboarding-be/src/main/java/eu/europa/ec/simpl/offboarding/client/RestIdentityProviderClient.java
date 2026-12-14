package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.Participant;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpMethod;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

/** The Identity Provider over HTTP (I3 to I6), with the retries of D133. */
public class RestIdentityProviderClient implements IdentityProviderClient {

    static final int PAGE_SIZE = 100;
    static final int MAX_PAGES = 100;
    private static final Set<String> CREDENTIAL_STATUSES = Set.of("VALID", "SUSPENDED", "REVOKED", "EXPIRED");

    private final String baseUrl;
    private final NeighbourHttp http;
    private final RetryPolicy retry;
    private final TokenService tokens;

    public RestIdentityProviderClient(String baseUrl, NeighbourHttp http, RetryPolicy retry, TokenService tokens) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = http;
        this.retry = retry;
        this.tokens = tokens;
    }

    @Override
    public Optional<Participant> participant(UUID participantId, Deadline deadline) {
        HttpAnswer answer =
                get(uri("/participants/{id}", participantId), tokens.serviceToken("participant:read"), deadline);
        if (answer.status() == 404) {
            return Optional.empty();
        }
        requireOk(answer, "getParticipant");
        return Optional.of(ParticipantParser.parse(JsonAnswers.parse(answer.body()), participantId));
    }

    @Override
    public ParticipantStatus status(UUID participantId, Deadline deadline) {
        HttpAnswer answer =
                get(uri("/participants/{id}/status", participantId), tokens.serviceToken("participant:read"), deadline);
        requireOk(answer, "getParticipantStatus");
        JsonNode node = JsonAnswers.parse(answer.body());
        return ParticipantParser.status(JsonAnswers.text(node, "status"));
    }

    @Override
    public WriteOutcome setStatus(UUID participantId, ParticipantStatus status, Deadline deadline) {
        String token = tokens.serviceToken("participant:offboard");
        String body = "{\"status\":\"" + status.name() + "\"}";
        return write(HttpMethod.PUT, uri("/participants/{id}/status", participantId), token, body, deadline);
    }

    @Override
    public List<Credential> credentials(UUID participantId, String status, String token, Deadline deadline) {
        List<Credential> all = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            List<Credential> items = page(participantId, status, page, PAGE_SIZE, token, deadline);
            all.addAll(items);
            if (items.size() < PAGE_SIZE) {
                return all;
            }
        }
        return all;
    }

    @Override
    public boolean anyCredential(UUID participantId, String status, String token, Deadline deadline) {
        return !page(participantId, status, 0, PAGE_SIZE, token, deadline).isEmpty();
    }

    private List<Credential> page(
            UUID participantId, String status, int page, int size, String token, Deadline deadline) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl + "/participants/{id}/credentials")
                .queryParam("status", status)
                .queryParam("page", page)
                .queryParam("pageSize", size)
                .buildAndExpand(participantId)
                .toUri();
        HttpAnswer answer = get(uri, token, deadline);
        requireOk(answer, "getParticipantCredentials");
        JsonNode items = JsonAnswers.parse(answer.body()).get("items");
        if (items == null || !items.isArray() || items.size() > size) {
            throw new NeighbourUnavailableException("The credential list has no valid items");
        }
        List<Credential> credentials = new ArrayList<>();
        for (JsonNode item : items) {
            String id = JsonAnswers.text(item, "credentialId");
            String itemStatus = JsonAnswers.text(item, "status");
            if (id == null || id.isBlank() || id.length() > 64 || !CREDENTIAL_STATUSES.contains(itemStatus)) {
                throw new NeighbourUnavailableException("A listed credential is not valid");
            }
            if (status.equals(itemStatus)) {
                credentials.add(new Credential(id, itemStatus));
            }
        }
        return credentials;
    }

    @Override
    public String credentialStatus(String credentialId, String token, Deadline deadline) {
        HttpAnswer answer = get(uri("/credentials/{id}", credentialId), token, deadline);
        requireOk(answer, "getCredential");
        String status = JsonAnswers.text(JsonAnswers.parse(answer.body()), "status");
        if (!CREDENTIAL_STATUSES.contains(status)) {
            throw new NeighbourUnavailableException("The credential has no valid status");
        }
        return status;
    }

    @Override
    public WriteOutcome changeCredential(
            String credentialId, String status, String reason, String token, Deadline deadline) {
        String body = JsonAnswers.MAPPER.writeValueAsString(Map.of("status", status, "reason", reason));
        return write(HttpMethod.PATCH, uri("/credentials/{id}", credentialId), token, body, deadline);
    }

    private WriteOutcome write(HttpMethod method, URI uri, String token, String body, Deadline deadline) {
        try {
            HttpAnswer answer =
                    retry.execute(timeout -> http.send(method, uri, token, Map.of(), body, timeout), deadline);
            if (answer.ok()) {
                return WriteOutcome.DONE;
            }
            return answer.status() >= 400 && answer.status() < 500 ? WriteOutcome.REFUSED : WriteOutcome.FAILED;
        } catch (NeighbourUnavailableException e) {
            return WriteOutcome.FAILED;
        }
    }

    private HttpAnswer get(URI uri, String token, Deadline deadline) {
        return retry.execute(timeout -> http.send(HttpMethod.GET, uri, token, Map.of(), null, timeout), deadline);
    }

    private URI uri(String path, Object id) {
        return UriComponentsBuilder.fromUriString(baseUrl + path)
                .buildAndExpand(id)
                .toUri();
    }

    private static void requireOk(HttpAnswer answer, String operation) {
        if (answer.status() != 200) {
            throw new NeighbourUnavailableException(operation + " answered " + answer.status());
        }
    }
}
