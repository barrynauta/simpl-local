package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Security Attributes Provider tier 1 v2 (consumed API, README in specs/consumed-api/securityattributesprovider). */
@Component
public class SecurityAttributesClient {

    static final String NAME = "Security Attributes Provider";

    private final RestClient restClient;
    private final String baseUrl;
    private final ServiceAuth auth;

    public SecurityAttributesClient(
            RestClient dependencyRestClient, OnboardingProperties properties, ServiceAuth auth) {
        this.restClient = dependencyRestClient;
        this.baseUrl = properties.dependencies().securityAttributesProviderUrl();
        this.auth = auth;
    }

    /** Catalogue check: GET /tier1/v2/identityAttributes?enabled=true&unpaged=true, the codes of items[]. */
    public Set<String> enabledCodes(String callerToken) {
        String bearer = auth.bearer(callerToken);
        JsonNode answer = DependencyCalls.call(
                NAME,
                () -> restClient
                        .get()
                        .uri(baseUrl + "/tier1/v2/identityAttributes?enabled=true&unpaged=true")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .accept(MediaType.APPLICATION_JSON)
                        .retrieve()
                        .body(JsonNode.class));
        Set<String> codes = new LinkedHashSet<>();
        if (answer != null) {
            JsonNode items = answer.isArray() ? answer : answer.path("items");
            if (!items.isArray()) {
                items = answer.path("content");
            }
            for (JsonNode item : items) {
                String code = item.path("code").asString(null);
                if (code != null) {
                    codes.add(code);
                }
            }
        }
        return codes;
    }

    /** Assign at approval: PUT /tier1/v2/participants/{participantId}/identityAttributes with identifiers by code. */
    public void assign(UUID participantId, List<String> codes, String callerToken) {
        List<Map<String, String>> body =
                codes.stream().map(c -> Map.of("code", c)).toList();
        String bearer = auth.bearer(callerToken);
        DependencyCalls.run(
                NAME,
                () -> restClient
                        .put()
                        .uri(baseUrl + "/tier1/v2/participants/{id}/identityAttributes", participantId)
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .toBodilessEntity());
    }
}
