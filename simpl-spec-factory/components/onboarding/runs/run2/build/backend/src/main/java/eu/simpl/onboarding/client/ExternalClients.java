package eu.simpl.onboarding.client;

import eu.simpl.onboarding.client.Dependencies.Dependency;
import eu.simpl.onboarding.config.OnboardingProperties;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Calls to the Identity Provider, the Security Attributes Provider and the Tier 1 authentication provider (E6). */
public final class ExternalClients {

    private ExternalClients() {
    }

    /** Identity Provider: create the participant at approval, delete it as compensation (D17, D70). */
    @Component
    public static class IdpClient {
        private final RestClient rest;
        private final Dependencies deps;
        private final String base;

        public IdpClient(@Qualifier("dependencyRestClient") RestClient rest, Dependencies deps,
                         OnboardingProperties props) {
            this.rest = rest;
            this.deps = deps;
            this.base = props.endpoints().idp();
        }

        /** POST /participants with Idempotency-Key = the onboarding request id, so a retry never doubles it. */
        public UUID createParticipant(UUID requestId, String organization, String contactEmail,
                                      String participantType) {
            Map<String, Object> body = Map.of("onboardingRequestId", requestId.toString(),
                    "organization", organization, "contactEmail", contactEmail, "participantType", participantType);
            JsonNode answer = deps.idempotent(Dependency.IDENTITY_PROVIDER, () -> rest.post()
                    .uri(base + "/participants")
                    .header("Idempotency-Key", requestId.toString())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class));
            if (answer == null || !answer.path("participantId").isString()) {
                throw Dependencies.unusable(Dependency.IDENTITY_PROVIDER);
            }
            try {
                return UUID.fromString(answer.path("participantId").asString());
            } catch (IllegalArgumentException e) {
                throw Dependencies.unusable(Dependency.IDENTITY_PROVIDER);
            }
        }

        public void deleteParticipant(UUID participantId) {
            deps.idempotent(Dependency.IDENTITY_PROVIDER, () -> rest.delete()
                    .uri(base + "/participants/{id}", participantId)
                    .retrieve()
                    .toBodilessEntity());
        }
    }

    /** Security Attributes Provider: the catalogue of identity attribute codes and their assignment (D17, D73). */
    @Component
    public static class SapClient {
        private final RestClient rest;
        private final Dependencies deps;
        private final String base;

        public SapClient(@Qualifier("dependencyRestClient") RestClient rest, Dependencies deps,
                         OnboardingProperties props) {
            this.rest = rest;
            this.deps = deps;
            this.base = props.endpoints().sap();
        }

        /** The codes of the catalogue; accepts an array of {code, ...} objects or of strings. */
        public Set<String> catalogue() {
            JsonNode answer = deps.idempotent(Dependency.SECURITY_ATTRIBUTES_PROVIDER, () -> rest.get()
                    .uri(base + "/identityAttributes")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class));
            JsonNode items = answer != null && answer.isObject() && answer.has("content") ? answer.get("content")
                    : answer;
            if (items == null || !items.isArray()) {
                throw Dependencies.unusable(Dependency.SECURITY_ATTRIBUTES_PROVIDER);
            }
            Set<String> codes = new LinkedHashSet<>();
            for (JsonNode item : items) {
                if (item.isString()) {
                    codes.add(item.asString());
                } else if (item.path("code").isString()) {
                    codes.add(item.path("code").asString());
                }
            }
            return codes;
        }

        /** Returns the codes that are not in the catalogue. */
        public List<String> unknownCodes(List<String> codes) {
            if (codes.isEmpty()) {
                return List.of();
            }
            Set<String> catalogue = catalogue();
            List<String> unknown = new ArrayList<>();
            for (String code : codes) {
                if (!catalogue.contains(code)) {
                    unknown.add(code);
                }
            }
            return unknown;
        }

        public void assign(UUID participantId, List<String> codes) {
            List<Map<String, String>> body = codes.stream().map(c -> Map.of("code", c)).toList();
            deps.idempotent(Dependency.SECURITY_ATTRIBUTES_PROVIDER, () -> rest.put()
                    .uri(base + "/participants/{id}/identityAttributes", participantId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity());
        }
    }

    /** Tier 1 authentication provider: the eIDAS document of a user (D10, D18, D69). */
    @Component
    public static class Tier1AuthClient {
        public static final int MAX_BYTES = 1024 * 1024;

        private final RestClient rest;
        private final Dependencies deps;
        private final String base;

        public Tier1AuthClient(@Qualifier("dependencyRestClient") RestClient rest, Dependencies deps,
                               OnboardingProperties props) {
            this.rest = rest;
            this.deps = deps;
            this.base = props.endpoints().tier1Auth();
        }

        public byte[] eidasDocument(String userId) {
            byte[] body = deps.idempotent(Dependency.TIER1_AUTH, () -> rest.get()
                    .uri(base + "/eidas/{userId}", userId)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(byte[].class));
            if (body == null || body.length == 0 || body.length > MAX_BYTES) {
                throw new eu.simpl.onboarding.web.ApiException(eu.simpl.onboarding.web.ProblemType
                        .DEPENDENCY_UNAVAILABLE, "The Tier 1 authentication provider sent no usable eIDAS document");
            }
            return body;
        }
    }
}
