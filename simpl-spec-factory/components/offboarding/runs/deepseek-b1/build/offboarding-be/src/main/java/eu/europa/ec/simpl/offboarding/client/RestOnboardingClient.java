package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.Tier1UsersResponse;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** RestClient implementation of the Onboarding Tier 1 user read (I14), with the service token. */
@Component
public class RestOnboardingClient implements OnboardingClient {

    private static final String SCOPE_TIER1_USERS_READ = "tier1Users:read";

    private final NeighbourHttpClient http;
    private final RestClient client;
    private final TokenService tokens;

    public RestOnboardingClient(NeighbourHttpClient http, OffboardingProperties props, TokenService tokens) {
        this.http = http;
        this.client = http.client(props.getOnboardingBaseUrl());
        this.tokens = tokens;
    }

    @Override
    public Tier1UsersResponse getParticipantTier1Users(UUID participantId) {
        return http.call(() -> {
            RestClient.RequestHeadersSpec<?> spec = client.get().uri("/participants/{id}/tier1Users", participantId);
            http.addHeaders(spec, tokens.serviceToken(SCOPE_TIER1_USERS_READ));
            return spec.retrieve().body(Tier1UsersResponse.class);
        });
    }
}
