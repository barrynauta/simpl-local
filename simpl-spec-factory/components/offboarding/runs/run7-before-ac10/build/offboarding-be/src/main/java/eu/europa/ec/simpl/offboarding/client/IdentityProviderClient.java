package eu.europa.ec.simpl.offboarding.client;

import static eu.europa.ec.simpl.offboarding.client.HttpJson.AUTHORIZATION;
import static eu.europa.ec.simpl.offboarding.client.HttpJson.bearer;
import static eu.europa.ec.simpl.offboarding.client.HttpJson.malformed;
import static eu.europa.ec.simpl.offboarding.client.HttpJson.text;

import eu.europa.ec.simpl.offboarding.domain.Credential;
import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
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

/** Identity Provider Tier 1: participant read (participant:read), status (participant:offboard), credentials. */
public class IdentityProviderClient implements Ports.IdentityProvider {
    static final int PAGE_SIZE = 100;
    static final int MAX_PAGES = 1000;
    private final RestClient rest;
    private final ServiceTokens tokens;
    private final TimeBox timeBox;
    private final int maxBytes;

    public IdentityProviderClient(RestClient rest, ServiceTokens tokens, TimeBox timeBox, int maxBytes) {
        this.rest = rest;
        this.tokens = tokens;
        this.timeBox = timeBox;
        this.maxBytes = maxBytes;
    }

    @Override
    public Optional<ParticipantInfo> getParticipant(UUID participantId, Deadline deadline) {
        String what = "getParticipant";
        try {
            JsonNode body = timeBox.call(
                    deadline,
                    what,
                    () -> HttpJson.exchange(what, maxBytes, () -> rest.get()
                            .uri("/participants/{id}", participantId)
                            .header(AUTHORIZATION, bearer(tokens.token(ServiceTokens.PARTICIPANT_READ)))));
            return Optional.of(ParticipantMapper.participant(body, participantId));
        } catch (NeighbourException e) {
            if (e.kind() == NeighbourException.Kind.NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public ParticipantStatus getStatus(UUID participantId, Deadline deadline) {
        String what = "getParticipantStatus";
        JsonNode body = timeBox.call(
                deadline,
                what,
                () -> HttpJson.exchange(what, maxBytes, () -> rest.get()
                        .uri("/participants/{id}/status", participantId)
                        .header(AUTHORIZATION, bearer(tokens.token(ServiceTokens.PARTICIPANT_READ)))));
        return ParticipantMapper.status(text(body, "status"), what);
    }

    @Override
    public void setStatus(UUID participantId, ParticipantStatus status, Deadline deadline) {
        String what = "updateParticipantStatus";
        timeBox.call(
                deadline,
                what,
                () -> HttpJson.exchange(what, maxBytes, () -> rest.put()
                        .uri("/participants/{id}/status", participantId)
                        .header(AUTHORIZATION, bearer(tokens.token(ServiceTokens.PARTICIPANT_OFFBOARD)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("status", status.name()))));
    }

    @Override
    public List<Credential> listCredentials(
            UUID participantId, CredentialStatus status, String exchangedToken, Deadline deadline) {
        List<Credential> all = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            List<Credential> items = credentialPage(participantId, status, exchangedToken, page, deadline);
            all.addAll(items);
            if (items.size() < PAGE_SIZE) {
                break;
            }
        }
        return all;
    }

    private List<Credential> credentialPage(
            UUID participantId, CredentialStatus status, String token, int page, Deadline deadline) {
        String what = "getParticipantCredentials";
        JsonNode body = timeBox.call(
                deadline,
                what,
                () -> HttpJson.exchange(what, maxBytes, () -> rest.get()
                        .uri(b -> b.path("/participants/{id}/credentials")
                                .queryParam("status", status.name())
                                .queryParam("page", page)
                                .queryParam("pageSize", PAGE_SIZE)
                                .build(participantId))
                        .header(AUTHORIZATION, bearer(token))));
        JsonNode items = body == null ? null : body.get("items");
        if (items == null || !items.isArray()) {
            throw malformed(what);
        }
        List<Credential> credentials = new ArrayList<>();
        for (JsonNode item : items) {
            String id = text(item, "credentialId");
            if (id == null) {
                throw malformed(what);
            }
            credentials.add(new Credential(id, ParticipantMapper.credentialStatus(text(item, "status"), what)));
        }
        return credentials;
    }

    @Override
    public CredentialStatus readCredential(String credentialId, String exchangedToken, Deadline deadline) {
        String what = "getCredential";
        JsonNode body = timeBox.call(
                deadline,
                what,
                () -> HttpJson.exchange(what, maxBytes, () -> rest.get()
                        .uri("/credentials/{id}", credentialId)
                        .header(AUTHORIZATION, bearer(exchangedToken))));
        return ParticipantMapper.credentialStatus(text(body, "status"), what);
    }

    @Override
    public void updateCredential(
            String credentialId, CredentialStatus status, String reason, String exchangedToken, Deadline deadline) {
        String what = "updateCredential";
        timeBox.call(
                deadline,
                what,
                () -> HttpJson.exchange(what, maxBytes, () -> rest.patch()
                        .uri("/credentials/{id}", credentialId)
                        .header(AUTHORIZATION, bearer(exchangedToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("status", status.name(), "reason", reason))));
    }
}
