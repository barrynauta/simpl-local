package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.net.ssl.SSLContext;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Keycloak admin API through the onboarding-be service account (E1, D72): put an applicant in the 'applicants' group
 * (which carries the APPLICANT role), list the NOTARY users for e-mail, and delete an applicant account.
 */
@Component
public class KeycloakAdmin {

    private static final Map<String, String> JSON = Map.of("Accept", "application/json");

    private final OnboardingProperties.Keycloak config;
    private final Dependency keycloak;
    private String token;
    private Instant tokenExpiry = Instant.EPOCH;
    private String groupId;

    public KeycloakAdmin(OnboardingProperties props, SSLContext dependencySsl) {
        this.config = props.keycloak();
        this.keycloak = new Dependency("Keycloak admin API", dependencySsl);
    }

    /** A recipient of a role e-mail. */
    public record UserContact(String email, String firstName) {}

    private String adminBase() {
        return config.adminUrl() + "/admin/realms/" + config.realm();
    }

    private synchronized String token() {
        if (token != null && Instant.now().isBefore(tokenExpiry)) {
            return token;
        }
        String form = "grant_type=client_credentials&client_id=" + enc(config.clientId()) + "&client_secret="
                + enc(config.clientSecret());
        HttpRequest request = Dependency.request(
                        config.adminUrl() + "/realms/" + config.realm() + "/protocol/openid-connect/token",
                        Map.of("Content-Type", "application/x-www-form-urlencoded"))
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        Dependency.Answer answer = keycloak.call(request, true);
        JsonNode node = Json.tryParse(answer.body());
        if (!answer.ok() || node == null || !node.path("access_token").isString()) {
            throw keycloak.unusable(answer);
        }
        token = node.path("access_token").stringValue();
        long seconds = Math.max(10, node.path("expires_in").asLong(60) - 10);
        tokenExpiry = Instant.now().plusSeconds(seconds);
        return token;
    }

    private HttpRequest.Builder authorized(String url) {
        return Dependency.request(url, JSON).header("Authorization", "Bearer " + token());
    }

    private synchronized String applicantsGroupId() {
        if (groupId != null) {
            return groupId;
        }
        String url = adminBase() + "/groups?exact=true&search=" + enc(config.applicantsGroup());
        Dependency.Answer answer = keycloak.call(authorized(url).GET().build(), true);
        JsonNode node = Json.tryParse(answer.body());
        if (!answer.ok() || node == null || !node.isArray()) {
            throw keycloak.unusable(answer);
        }
        for (JsonNode group : node) {
            if (config.applicantsGroup().equals(group.path("name").asString(""))) {
                groupId = group.path("id").asString();
                return groupId;
            }
        }
        throw keycloak.unusable(answer);
    }

    /** Gives the user the APPLICANT role through membership of the applicants group (D14, D72). */
    public void grantApplicantRole(String userId) {
        String url = adminBase() + "/users/" + enc(userId) + "/groups/" + applicantsGroupId();
        Dependency.Answer answer = keycloak.call(
                authorized(url).PUT(HttpRequest.BodyPublishers.noBody()).build(), true);
        if (!answer.ok()) {
            throw keycloak.unusable(answer);
        }
    }

    /** Users holding the role directly or through a group, with their e-mail. */
    public List<UserContact> usersWithRole(String role) {
        List<UserContact> contacts = new ArrayList<>();
        int first = 0;
        while (true) {
            String url =
                    adminBase() + "/roles/" + enc(role) + "/users?briefRepresentation=true&first=" + first + "&max=100";
            Dependency.Answer answer = keycloak.call(authorized(url).GET().build(), true);
            JsonNode node = Json.tryParse(answer.body());
            if (!answer.ok() || node == null || !node.isArray()) {
                throw keycloak.unusable(answer);
            }
            for (JsonNode user : node) {
                String email = user.path("email").asString("");
                if (!email.isBlank() && user.path("enabled").asBoolean(true)) {
                    contacts.add(new UserContact(email, user.path("firstName").asString("")));
                }
            }
            if (node.size() < 100) {
                return contacts;
            }
            first += 100;
        }
    }

    /** Deletes the account; an account that is already gone counts as deleted (D13). */
    public void deleteUser(String userId) {
        String url = adminBase() + "/users/" + enc(userId);
        Dependency.Answer answer = keycloak.call(authorized(url).DELETE().build(), true);
        if (!answer.ok() && answer.status() != 404) {
            throw keycloak.unusable(answer);
        }
    }

    private static String enc(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
