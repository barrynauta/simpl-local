package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.web.ApiException;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.net.ssl.SSLContext;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Clients of the stubbed dependencies of E6: Identity Provider (/idp), Security Attributes Provider (/sap), Users and
 * Roles (/usersroles) and the Tier 1 authentication provider (/t1auth).
 */
@Component
public class Dependencies {

    private static final Map<String, String> JSON =
            Map.of("Content-Type", "application/json", "Accept", "application/json");
    private static final int MAX_EIDAS_DOCUMENT_BYTES = 1024 * 1024;

    private final OnboardingProperties.Dependencies urls;
    private final Dependency idp;
    private final Dependency sap;
    private final Dependency usersRoles;
    private final Dependency tier1;

    public Dependencies(OnboardingProperties props, SSLContext dependencySsl) {
        this.urls = props.dependencies();
        this.idp = new Dependency("Identity Provider", dependencySsl);
        this.sap = new Dependency("Security Attributes Provider", dependencySsl);
        this.usersRoles = new Dependency("Users and Roles service", dependencySsl);
        this.tier1 = new Dependency("Tier 1 authentication provider", dependencySsl);
    }

    /** Creates the participant (D17 step 2); the request id is the reference and the idempotency key (D70). */
    public UUID createParticipant(UUID requestId, String organization, String contactEmail, String participantType) {
        Map<String, Object> body = Map.of(
                "onboardingRequestId", requestId.toString(),
                "organization", organization,
                "contactEmail", contactEmail,
                "participantType", participantType);
        HttpRequest request = Dependency.request(urls.identityProviderUrl() + "/participants", JSON)
                .header("Idempotency-Key", requestId.toString())
                .POST(HttpRequest.BodyPublishers.ofByteArray(Json.bytes(body)))
                .build();
        Dependency.Answer answer = idp.call(request, true);
        JsonNode node = Json.tryParse(answer.body());
        if (!answer.ok() || node == null || !node.path("participantId").isString()) {
            throw idp.unusable(answer);
        }
        try {
            return UUID.fromString(node.path("participantId").stringValue());
        } catch (IllegalArgumentException e) {
            throw idp.unusable(answer);
        }
    }

    /** Compensation of D17 and D70: removes the participant again. */
    public void deleteParticipant(UUID participantId) {
        HttpRequest request = Dependency.request(urls.identityProviderUrl() + "/participants/" + participantId, JSON)
                .DELETE()
                .build();
        Dependency.Answer answer = idp.call(request, true);
        if (!answer.ok() && answer.status() != 404) {
            throw idp.unusable(answer);
        }
    }

    /** Assigns the identity attributes to the participant (D17 step 3). */
    public void assignIdentityAttributes(UUID participantId, List<String> codes) {
        List<Map<String, String>> body =
                codes.stream().map(c -> Map.of("code", c)).toList();
        HttpRequest request = Dependency.request(
                        urls.securityAttributesProviderUrl() + "/participants/" + participantId + "/identityAttributes",
                        JSON)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(Json.bytes(body)))
                .build();
        Dependency.Answer answer = sap.call(request, true);
        if (!answer.ok()) {
            throw sap.unusable(answer);
        }
    }

    /** The identity attribute codes the Security Attributes Provider knows (D17, D73). */
    public Set<String> identityAttributeCatalogue() {
        HttpRequest request = Dependency.request(urls.securityAttributesProviderUrl() + "/identityAttributes", JSON)
                .GET()
                .build();
        Dependency.Answer answer = sap.call(request, true);
        JsonNode node = Json.tryParse(answer.body());
        if (!answer.ok() || node == null) {
            throw sap.unusable(answer);
        }
        JsonNode list = node.isArray() ? node : firstArray(node);
        if (list == null) {
            throw sap.unusable(answer);
        }
        Set<String> codes = new LinkedHashSet<>();
        for (JsonNode item : list) {
            if (item.isString()) {
                codes.add(item.stringValue());
            } else if (item.path("code").isString()) {
                codes.add(item.path("code").stringValue());
            }
        }
        return codes;
    }

    private static JsonNode firstArray(JsonNode node) {
        for (String field : List.of("content", "items", "identityAttributes", "codes")) {
            if (node.path(field).isArray()) {
                return node.path(field);
            }
        }
        return null;
    }

    /** Checks every code against the catalogue; unknown codes answer 400 invalidInput (D73). */
    public void requireKnownIdentityAttributes(List<String> codes) {
        if (codes.isEmpty()) {
            return;
        }
        Set<String> known = identityAttributeCatalogue();
        List<String> unknown = new ArrayList<>();
        for (String code : codes) {
            if (!known.contains(code)) {
                unknown.add(code);
            }
        }
        if (!unknown.isEmpty()) {
            throw ApiException.invalid("Unknown identity attribute codes: " + String.join(", ", unknown));
        }
    }

    /** True when the user has an open role request in Users and Roles (D14, SIMPL-21602/AC8). */
    public boolean hasPendingRoleRequest(String userId) {
        String url = urls.usersRolesUrl() + "/roleRequests?userId=" + URLEncoder.encode(userId, StandardCharsets.UTF_8);
        Dependency.Answer answer =
                usersRoles.call(Dependency.request(url, JSON).GET().build(), true);
        JsonNode node = Json.tryParse(answer.body());
        if (!answer.ok() || node == null) {
            throw usersRoles.unusable(answer);
        }
        JsonNode list = node.isArray() ? node : firstArray(node);
        return list != null && !list.isEmpty();
    }

    /**
     * Fetches the eIDAS document of the user from the Tier 1 authentication provider (D18): a JSON object of at most
     * 1 MiB, else 503.
     */
    public byte[] fetchEidasDocument(String userId) {
        String url = urls.tier1AuthUrl() + "/eidas/" + URLEncoder.encode(userId, StandardCharsets.UTF_8);
        Dependency.Answer answer =
                tier1.call(Dependency.request(url, JSON).GET().build(), true);
        if (!answer.ok() || answer.body() == null || answer.body().length > MAX_EIDAS_DOCUMENT_BYTES) {
            throw tier1.unusable(answer);
        }
        JsonNode node = Json.tryParse(answer.body());
        if (node == null || !node.isObject()) {
            throw tier1.unusable(answer);
        }
        return answer.body();
    }

    public ApiException tier1Unusable() {
        return tier1.unusable(new Dependency.Answer(200, new byte[0]));
    }
}
