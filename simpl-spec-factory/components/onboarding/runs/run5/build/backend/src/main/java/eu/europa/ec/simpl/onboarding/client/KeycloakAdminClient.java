package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Keycloak admin REST: NOTARY recipients (D20) and applicant account deletion (D13, SIMPL-24269). */
@Component
public class KeycloakAdminClient {

    static final String NAME = "Keycloak";

    private final RestClient restClient;
    private final ServiceAuth auth;
    private final OnboardingProperties.Dependencies deps;

    public KeycloakAdminClient(RestClient dependencyRestClient, ServiceAuth auth, OnboardingProperties properties) {
        this.restClient = dependencyRestClient;
        this.auth = auth;
        this.deps = properties.dependencies();
    }

    /** E-mail addresses of the users holding the NOTARY realm role in the authority realm. */
    public List<String> notaryEmails() {
        String token = auth.authorityToken();
        JsonNode users = DependencyCalls.call(
                NAME,
                () -> restClient
                        .get()
                        .uri(
                                deps.keycloakUrl() + "/admin/realms/{realm}/roles/{role}/users?first=0&max=1000",
                                deps.authorityRealm(),
                                "NOTARY")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .retrieve()
                        .body(JsonNode.class));
        List<String> emails = new ArrayList<>();
        if (users != null) {
            for (JsonNode u : users) {
                String email = u.path("email").asString(null);
                if (email != null && !email.isBlank() && u.path("enabled").asBoolean(true)) {
                    emails.add(email);
                }
            }
        }
        return emails;
    }

    /** Deletes an applicant account in the onboarding realm; an account that is already gone counts as deleted. */
    public void deleteApplicant(String userId) {
        String token = auth.serviceToken();
        try {
            DependencyCalls.run(
                    NAME,
                    () -> restClient
                            .delete()
                            .uri(deps.keycloakUrl() + "/admin/realms/{realm}/users/{id}", deps.applicantRealm(), userId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .retrieve()
                            .toBodilessEntity());
        } catch (DependencyException e) {
            if (e.getStatus() == HttpStatus.NOT_FOUND || e.getCause() instanceof HttpClientErrorException.NotFound) {
                return;
            }
            throw e;
        }
    }
}
