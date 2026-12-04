package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/**
 * Keycloak admin API through the confidential client 'onboarding-be' and its service account (decision E1): assign
 * the APPLICANT realm role, list NOTARY users for e-mails, delete an applicant account. Keycloak owns the accounts;
 * this component never handles passwords (rule OWASP-08).
 */
@Component
public class KeycloakAdminClient {

    static final String DEPENDENCY = "keycloakAdmin";
    private static final int MAX_ROLE_USERS = 500;

    private final RestClient client;
    private final DependencyCaller caller;
    private final OnboardingProperties.Integrations config;
    private final Clock clock;
    private volatile String token;
    private volatile Instant tokenExpiry = Instant.EPOCH;

    public KeycloakAdminClient(
            RestClient.Builder builder, OnboardingProperties properties, DependencyCaller caller, Clock clock) {
        this.config = properties.integrations();
        this.client = builder.clone()
                .baseUrl(config.keycloakUrl())
                .requestFactory(DependencyCaller.requestFactory(DependencyCaller.READ_TIMEOUT))
                .build();
        this.caller = caller;
        this.clock = clock;
    }

    /**
     * Assigns a realm role to a user.
     *
     * @param userId the Keycloak subject
     * @param role the realm role name
     */
    public void assignRealmRole(String userId, String role) {
        caller.idempotent(DEPENDENCY, () -> {
            JsonNode representation = client.get()
                    .uri("/admin/realms/{realm}/roles/{role}", config.keycloakRealm(), role)
                    .headers(h -> h.setBearerAuth(accessToken()))
                    .retrieve()
                    .body(JsonNode.class);
            return client.post()
                    .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", config.keycloakRealm(), userId)
                    .headers(h -> h.setBearerAuth(accessToken()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(representation))
                    .retrieve()
                    .toBodilessEntity();
        });
    }

    /**
     * Lists the e-mail addresses of the users with a realm role.
     *
     * @param role the realm role
     * @return the e-mail addresses (users without e-mail are skipped)
     */
    public List<String> emailsOfRole(String role) {
        return caller.idempotent(DEPENDENCY, () -> {
            JsonNode users = client.get()
                    .uri(
                            "/admin/realms/{realm}/roles/{role}/users?first=0&max={max}",
                            config.keycloakRealm(),
                            role,
                            MAX_ROLE_USERS)
                    .headers(h -> h.setBearerAuth(accessToken()))
                    .retrieve()
                    .body(JsonNode.class);
            List<String> emails = new ArrayList<>();
            if (users != null && users.isArray()) {
                for (JsonNode user : users) {
                    String email = Json.text(user.get("email"));
                    if (email != null && !email.isBlank()) {
                        emails.add(email);
                    }
                }
            }
            return emails;
        });
    }

    /**
     * Deletes a user account. A user that no longer exists counts as deleted.
     *
     * @param userId the Keycloak subject
     */
    public void deleteUser(String userId) {
        caller.idempotent(DEPENDENCY, () -> {
            try {
                return client.delete()
                        .uri("/admin/realms/{realm}/users/{id}", config.keycloakRealm(), userId)
                        .headers(h -> h.setBearerAuth(accessToken()))
                        .retrieve()
                        .toBodilessEntity();
            } catch (HttpClientErrorException e) {
                if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                    return null;
                }
                throw e;
            }
        });
    }

    private String accessToken() {
        Instant now = clock.instant();
        if (token != null && now.isBefore(tokenExpiry)) {
            return token;
        }
        synchronized (this) {
            if (token != null && clock.instant().isBefore(tokenExpiry)) {
                return token;
            }
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", config.keycloakClientId());
            form.add("client_secret", config.keycloakClientSecret());
            JsonNode answer = client.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", config.keycloakRealm())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);
            String value = answer == null ? null : Json.text(answer.get("access_token"));
            if (value == null) {
                throw new DependencyCaller.InvalidAnswerException("Keycloak answered no access token");
            }
            long expiresIn = answer.has("expires_in") ? answer.get("expires_in").asLong(60) : 60;
            token = value;
            tokenExpiry = clock.instant().plusSeconds(Math.max(5, expiresIn - 30));
            return token;
        }
    }

    /** True when the value looks like a Keycloak user id (a UUID); guards path building. */
    static boolean isUserId(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
