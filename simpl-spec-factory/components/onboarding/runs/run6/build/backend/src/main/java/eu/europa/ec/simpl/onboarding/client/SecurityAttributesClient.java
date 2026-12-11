package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Security Attributes Provider tier1 v2: code check and assignment of identity attributes (D17). */
@Component
public class SecurityAttributesClient {

    static final String NAME = "Security Attributes Provider";

    private final RestClient client;

    public SecurityAttributesClient(RestClient.Builder builder, OnboardingProperties props) {
        var d = props.dependencies();
        this.client = Http.client(builder, d.securityAttributesProviderUrl(), d.connectTimeout(), d.readTimeout());
    }

    /** True when the catalogue has an enabled attribute with exactly this code. */
    public boolean isKnownCode(String code) {
        Map<?, ?> page = Http.call(
                NAME,
                () -> client.get()
                        .uri(u -> u.path("/tier1/v2/identityAttributes")
                                .queryParam("code", "{code}")
                                .queryParam("enabled", true)
                                .queryParam("unpaged", true)
                                .build(code))
                        .retrieve()
                        .body(Map.class));
        if (page == null || !(page.get("items") instanceof List<?> items)) {
            return false;
        }
        return items.stream().anyMatch(i -> i instanceof Map<?, ?> m && code.equals(m.get("code")));
    }

    public void assign(UUID participantId, List<String> codes) {
        List<Map<String, String>> body =
                codes.stream().map(c -> Map.of("code", c)).toList();
        Http.run(
                NAME,
                () -> client.put()
                        .uri("/tier1/v2/participants/{id}/identityAttributes", participantId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .toBodilessEntity());
    }
}
