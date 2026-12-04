package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Tier 1 authentication provider: GET /eidas/{userId} answers the eIDAS document of the user (decisions E6, D18). The
 * body is read up to 1 MiB; anything larger is refused.
 */
@Component
public class Tier1AuthClient {

    static final String DEPENDENCY = "tier1AuthenticationProvider";
    public static final int MAX_DOCUMENT_BYTES = 1024 * 1024;

    private final RestClient client;
    private final DependencyCaller caller;

    public Tier1AuthClient(RestClient.Builder builder, OnboardingProperties properties, DependencyCaller caller) {
        this.client = builder.clone()
                .baseUrl(properties.integrations().tier1AuthUrl())
                .requestFactory(DependencyCaller.requestFactory(DependencyCaller.READ_TIMEOUT))
                .build();
        this.caller = caller;
    }

    /**
     * Fetches the raw eIDAS document.
     *
     * @param userId the Keycloak subject of the applicant
     * @return the raw bytes, at most 1 MiB
     */
    public byte[] fetchEidasDocument(String userId) {
        return caller.idempotent(
                DEPENDENCY, () -> client.get().uri("/eidas/{userId}", userId).exchange((request, response) -> {
                    if (!response.getStatusCode().is2xxSuccessful()) {
                        throw new DependencyCaller.InvalidAnswerException("The Tier 1 authentication provider answered "
                                + response.getStatusCode().value());
                    }
                    return readLimited(response.getBody());
                }));
    }

    static byte[] readLimited(InputStream body) throws IOException {
        byte[] bytes = body.readNBytes(MAX_DOCUMENT_BYTES + 1);
        if (bytes.length > MAX_DOCUMENT_BYTES) {
            throw new DependencyCaller.InvalidAnswerException("The eIDAS document is larger than 1 MiB");
        }
        return bytes;
    }
}
