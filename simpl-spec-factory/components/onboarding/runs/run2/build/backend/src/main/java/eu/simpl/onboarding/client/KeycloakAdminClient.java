package eu.simpl.onboarding.client;

import eu.simpl.onboarding.client.Dependencies.Dependency;
import eu.simpl.onboarding.config.OnboardingProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/**
 * Keycloak admin REST API with the onboarding-be service account (E1, D72): assign the APPLICANT realm role and put
 * the user in the applicants group (D14), delete an applicant account (D13), list NOTARY e-mails (D20).
 */
@Component
public class KeycloakAdminClient {

    private static final String REGISTRATION = "keycloak-admin";

    private final RestClient rest;
    private final Dependencies deps;
    private final OAuth2AuthorizedClientManager tokens;
    private final String base;
    private final String applicantsGroup;

    private final org.springframework.security.oauth2.client.OAuth2AuthorizedClientService tokenStore;

    public KeycloakAdminClient(@Qualifier("dependencyRestClient") RestClient rest, Dependencies deps,
                               OAuth2AuthorizedClientManager tokens,
                               org.springframework.security.oauth2.client.OAuth2AuthorizedClientService tokenStore,
                               OnboardingProperties props) {
        this.tokenStore = tokenStore;
        this.rest = rest;
        this.deps = deps;
        this.tokens = tokens;
        this.base = props.keycloak().adminBaseUrl();
        this.applicantsGroup = props.keycloak().applicantsGroup();
    }

    /**
     * One admin call with the idempotent retry policy of D23. A 401 means the cached service-account token is no
     * longer accepted (for example after a Keycloak key rotation): the token is dropped and the call runs once more.
     */
    private <T> T keycloak(java.util.function.Supplier<T> call) {
        return deps.idempotent(Dependency.KEYCLOAK, () -> {
            try {
                return call.get();
            } catch (HttpClientErrorException.Unauthorized e) {
                tokenStore.removeAuthorizedClient(REGISTRATION, "onboarding-be");
                return call.get();
            }
        });
    }

    private String bearer() {
        OAuth2AuthorizeRequest request = OAuth2AuthorizeRequest.withClientRegistrationId(REGISTRATION)
                .principal(new UsernamePasswordAuthenticationToken("onboarding-be", null, List.of()))
                .build();
        OAuth2AuthorizedClient client = tokens.authorize(request);
        if (client == null) {
            throw Dependencies.unusable(Dependency.KEYCLOAK);
        }
        return "Bearer " + client.getAccessToken().getTokenValue();
    }

    /** Assigns the APPLICANT realm role and adds the user to the applicants group. */
    public void makeApplicant(String userId) {
        keycloak(() -> {
            JsonNode role = rest.get().uri(base + "/roles/APPLICANT").header("Authorization", bearer())
                    .accept(MediaType.APPLICATION_JSON).retrieve().body(JsonNode.class);
            Map<String, Object> mapping = Map.of("id", role.path("id").asString(), "name", "APPLICANT");
            rest.post().uri(base + "/users/{id}/role-mappings/realm", userId).header("Authorization", bearer())
                    .contentType(MediaType.APPLICATION_JSON).body(List.of(mapping)).retrieve().toBodilessEntity();
            JsonNode groups = rest.get().uri(base + "/groups?search={name}&exact=true", applicantsGroup)
                    .header("Authorization", bearer()).accept(MediaType.APPLICATION_JSON).retrieve()
                    .body(JsonNode.class);
            if (groups != null && groups.isArray() && !groups.isEmpty()) {
                rest.put().uri(base + "/users/{id}/groups/{group}", userId, groups.get(0).path("id").asString())
                        .header("Authorization", bearer()).retrieve().toBodilessEntity();
            }
            return Boolean.TRUE;
        });
    }

    /** Deletes the account; an account that no longer exists counts as deleted. */
    public void deleteUser(String userId) {
        keycloak(() -> {
            try {
                rest.delete().uri(base + "/users/{id}", userId).header("Authorization", bearer()).retrieve()
                        .toBodilessEntity();
            } catch (HttpClientErrorException e) {
                if (e.getStatusCode() != HttpStatus.NOT_FOUND) {
                    throw e;
                }
            }
            return Boolean.TRUE;
        });
    }

    /** The e-mail addresses of every user with the NOTARY realm role. */
    public List<String> notaryEmails() {
        return keycloak(() -> {
            List<String> emails = new ArrayList<>();
            int first = 0;
            while (true) {
                JsonNode users = rest.get().uri(base + "/roles/NOTARY/users?first={f}&max=100", first)
                        .header("Authorization", bearer()).accept(MediaType.APPLICATION_JSON).retrieve()
                        .body(JsonNode.class);
                if (users == null || !users.isArray() || users.isEmpty()) {
                    return emails;
                }
                users.forEach(u -> {
                    if (u.path("email").isString() && u.path("enabled").asBoolean(true)) {
                        emails.add(u.path("email").asString());
                    }
                });
                if (users.size() < 100) {
                    return emails;
                }
                first += 100;
            }
        });
    }
}
