package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.CredentialRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantStatusRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** RestClient implementation of the Identity Provider Tier 1 operations (E101, D150). */
@Component
public class RestIdentityProviderClient implements IdentityProviderClient {

    private static final String SCOPE_PARTICIPANT_READ = "participant:read";
    private static final String SCOPE_PARTICIPANT_OFFBOARD = "participant:offboard";

    private final NeighbourHttpClient http;
    private final RestClient client;
    private final TokenService tokens;

    public RestIdentityProviderClient(NeighbourHttpClient http, OffboardingProperties props, TokenService tokens) {
        this.http = http;
        this.client = http.client(props.getIdpBaseUrl());
        this.tokens = tokens;
    }

    @Override
    public Optional<ParticipantRecord> getParticipant(UUID participantId) {
        return http.call(() -> {
            RestClient.RequestHeadersSpec<?> spec = client.get().uri("/participants/{id}", participantId);
            http.addHeaders(spec, tokens.serviceToken(SCOPE_PARTICIPANT_READ));
            try {
                return Optional.of(spec.retrieve().body(ParticipantRecord.class));
            } catch (RestClientResponseException e) {
                if (e.getStatusCode().value() == 404) {
                    return Optional.empty();
                }
                throw e;
            }
        });
    }

    @Override
    public Optional<ParticipantStatusRecord> getParticipantStatus(UUID participantId) {
        return http.call(() -> {
            RestClient.RequestHeadersSpec<?> spec = client.get().uri("/participants/{id}/status", participantId);
            http.addHeaders(spec, tokens.serviceToken(SCOPE_PARTICIPANT_READ));
            try {
                return Optional.of(spec.retrieve().body(ParticipantStatusRecord.class));
            } catch (RestClientResponseException e) {
                if (e.getStatusCode().value() == 404) {
                    return Optional.empty();
                }
                throw e;
            }
        });
    }

    @Override
    public void updateParticipantStatus(UUID participantId, String status) {
        http.call(() -> {
            RestClient.RequestBodySpec spec = client.put().uri("/participants/{id}/status", participantId);
            http.addHeaders(spec, tokens.serviceToken(SCOPE_PARTICIPANT_OFFBOARD));
            spec.body(Map.of("status", status));
            spec.retrieve().toBodilessEntity();
            return null;
        });
    }

    @Override
    public List<CredentialRecord> listCredentials(UUID participantId, String status, int page, int pageSize) {
        return http.call(() -> {
            RestClient.RequestHeadersSpec<?> spec = client.get().uri(uri -> uri.path("/participants/{id}/credentials")
                    .queryParam("status", status)
                    .queryParam("page", page)
                    .queryParam("pageSize", pageSize)
                    .build(participantId));
            http.addHeaders(spec, tokens.exchangedOperatorToken());
            CredentialPage pageResponse = spec.retrieve().body(CredentialPage.class);
            return pageResponse == null || pageResponse.items() == null ? List.of() : pageResponse.items();
        });
    }

    @Override
    public Optional<String> getCredentialStatus(String credentialId) {
        return http.call(() -> {
            RestClient.RequestHeadersSpec<?> spec = client.get().uri("/credentials/{credentialId}", credentialId);
            http.addHeaders(spec, tokens.exchangedOperatorToken());
            try {
                CredentialDetail detail = spec.retrieve().body(CredentialDetail.class);
                return detail == null ? Optional.empty() : Optional.ofNullable(detail.status());
            } catch (RestClientResponseException e) {
                if (e.getStatusCode().value() == 404) {
                    return Optional.empty();
                }
                throw e;
            }
        });
    }

    @Override
    public boolean updateCredential(String credentialId, String status, String reason) {
        return http.call(() -> {
            RestClient.RequestBodySpec spec = client.patch().uri("/credentials/{credentialId}", credentialId);
            http.addHeaders(spec, tokens.exchangedOperatorToken());
            spec.body(Map.of("status", status, "reason", reason));
            spec.retrieve().toBodilessEntity();
            return true;
        });
    }

    private record CredentialPage(List<CredentialRecord> items) {}

    private record CredentialDetail(String credentialId, String status) {}
}
