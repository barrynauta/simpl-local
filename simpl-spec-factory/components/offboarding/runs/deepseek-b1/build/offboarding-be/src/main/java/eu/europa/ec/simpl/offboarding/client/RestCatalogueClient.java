package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveResourceDescriptionSummary;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** RestClient implementation of the Catalogue count operation (I8), with the service token. */
@Component
public class RestCatalogueClient implements CatalogueClient {

    private static final String SCOPE_RESOURCE_DESCRIPTION_READ = "resourceDescription:read";

    private final NeighbourHttpClient http;
    private final RestClient client;
    private final TokenService tokens;

    public RestCatalogueClient(NeighbourHttpClient http, OffboardingProperties props, TokenService tokens) {
        this.http = http;
        this.client = http.client(props.getCatalogueBaseUrl());
        this.tokens = tokens;
    }

    @Override
    public ActiveResourceDescriptionSummary getActiveResourceDescriptionSummary(UUID participantId) {
        return http.call(() -> {
            RestClient.RequestHeadersSpec<?> spec =
                    client.get().uri("/participants/{id}/activeResourceDescriptionSummary", participantId);
            http.addHeaders(spec, tokens.serviceToken(SCOPE_RESOURCE_DESCRIPTION_READ));
            return spec.retrieve().body(ActiveResourceDescriptionSummary.class);
        });
    }
}
