package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Keycloak: client-credentials tokens for the backend's own calls, the NOTARY mail list, and applicant account
 * deletion (D13, D20, D22).
 */
@Component
public class KeycloakClient {

    static final String NAME = "Keycloak";

    private final RestClient client;
    private final OnboardingProperties.Keycloak kc;
    private final Clock clock;
    private final Map<String, CachedToken> tokens = new ConcurrentHashMap<>();

    record CachedToken(String value, Instant expires) {}

    public KeycloakClient(RestClient.Builder builder, OnboardingProperties props, Clock clock) {
        this.kc = props.keycloak();
        this.clock = clock;
        var d = props.dependencies();
        this.client = Http.client(builder, kc.url(), d.connectTimeout(), d.readTimeout());
    }

    /** A token of onboarding-be's own service account (onboarding-sa), used for the validator (D22, O49). */
    public String serviceToken() {
        return token(kc.serviceRealm(), kc.serviceClientId(), kc.serviceClientSecret());
    }

    String token(String realm, String clientId, String secret) {
        String key = realm + "|" + clientId;
        CachedToken cached = tokens.get(key);
        if (cached != null && cached.expires().isAfter(clock.instant())) {
            return cached.value();
        }
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", secret);
        Map<?, ?> answer = Http.call(
                NAME,
                () -> client.post()
                        .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(form)
                        .retrieve()
                        .body(Map.class));
        if (answer == null || answer.get("access_token") == null) {
            throw new DependencyException(NAME);
        }
        long expiresIn = answer.get("expires_in") instanceof Number n ? n.longValue() : 60;
        String value = answer.get("access_token").toString();
        tokens.put(key, new CachedToken(value, clock.instant().plusSeconds(Math.max(5, expiresIn - 30))));
        return value;
    }

    /**
     * E-mail addresses of every user with the NOTARY realm role in the notary realm. The role's user list needs
     * view-realm; with manage-users only (the test-client of the realm), the users are listed and their effective realm
     * roles read one by one.
     */
    public List<String> notaryEmails() {
        String token = token(kc.notaryRealm(), kc.notaryClientId(), kc.notaryClientSecret());
        try {
            return pageEmails(token, "/admin/realms/{realm}/roles/NOTARY/users?first={first}&max=100", null);
        } catch (DependencyException e) {
            if (e.status() != 403) {
                throw e;
            }
            return pageEmails(
                    token, "/admin/realms/{realm}/users?first={first}&max=100&briefRepresentation=true", token);
        }
    }

    private List<String> pageEmails(String token, String uri, String checkRolesWith) {
        List<String> emails = new ArrayList<>();
        int first = 0;
        while (true) {
            int from = first;
            List<?> users = Http.call(
                    NAME,
                    () -> client.get()
                            .uri(uri, kc.notaryRealm(), from)
                            .header("Authorization", "Bearer " + token)
                            .retrieve()
                            .body(List.class));
            if (users == null || users.isEmpty()) {
                break;
            }
            for (Object u : users) {
                if (u instanceof Map<?, ?> m
                        && m.get("email") != null
                        && (checkRolesWith == null || isNotary(checkRolesWith, String.valueOf(m.get("id"))))) {
                    emails.add(m.get("email").toString());
                }
            }
            if (users.size() < 100) {
                break;
            }
            first += 100;
        }
        return emails;
    }

    private boolean isNotary(String token, String userId) {
        List<?> roles = Http.call(
                NAME,
                () -> client.get()
                        .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm/composite", kc.notaryRealm(), userId)
                        .header("Authorization", "Bearer " + token)
                        .retrieve()
                        .body(List.class));
        return roles != null
                && roles.stream().anyMatch(r -> r instanceof Map<?, ?> m && "NOTARY".equals(m.get("name")));
    }

    /** Deletes a user of the applicant realm; an unknown user counts as deleted. */
    public void deleteUser(String realm, String userId) {
        String token = serviceToken();
        try {
            client.delete()
                    .uri("/admin/realms/{realm}/users/{id}", realm, userId)
                    .header("Authorization", "Bearer " + token)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            return;
        } catch (RuntimeException e) {
            Http.run(NAME, () -> {
                throw e;
            });
        }
    }
}
