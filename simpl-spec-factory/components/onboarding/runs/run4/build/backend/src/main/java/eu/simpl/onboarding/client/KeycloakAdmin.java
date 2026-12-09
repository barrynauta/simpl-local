package eu.simpl.onboarding.client;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import tools.jackson.databind.JsonNode;

/**
 * Keycloak Admin REST API: deletes applicant accounts (D13) with the onboarding-sa service account
 * (manage-users), and lists the e-mail addresses of NOTARY users of the authority realm (D20).
 */
@Component
public class KeycloakAdmin {

    private static final Logger LOG = LoggerFactory.getLogger(KeycloakAdmin.class);

    private final OnboardingProperties props;
    private final Http http;
    private final ServiceToken tokens;

    public KeycloakAdmin(OnboardingProperties props, Http http, ServiceToken tokens) {
        this.props = props;
        this.http = http;
        this.tokens = tokens;
    }

    /** Deletes the user; an unknown user counts as deleted. Other failures throw. */
    public void deleteApplicant(String userId) {
        try {
            http.client(props.clients().keycloakUrl()).delete()
                    .uri("/admin/realms/{realm}/users/{id}", props.clients().keycloakRealm(), userId)
                    .header("Authorization", "Bearer " + tokens.onboarding())
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            LOG.atInfo().addKeyValue("reason", "not found").log("Applicant account already gone");
        }
    }

    /** E-mail addresses of the NOTARY users; the configured static list when the lookup fails or is off. */
    public List<String> notaryEmails() {
        Set<String> out = new LinkedHashSet<>();
        String token = null;
        try {
            token = tokens.authority();
        } catch (RuntimeException e) {
            LOG.atWarn().addKeyValue("reason", e.getClass().getSimpleName()).setCause(e).log("NOTARY lookup token not available");
        }
        if (token != null) {
            try {
                JsonNode users = http.client(props.clients().keycloakUrl()).get()
                        .uri("/admin/realms/{realm}/roles/{role}/users?max=500", props.clients().notaryRealm(),
                                props.clients().notaryRole())
                        .header("Authorization", "Bearer " + token)
                        .retrieve()
                        .body(JsonNode.class);
                if (users != null && users.isArray()) {
                    for (JsonNode u : users) {
                        if (u.hasNonNull("email") && !u.get("email").asString().isBlank()) {
                            out.add(u.get("email").asString());
                        }
                    }
                }
            } catch (RuntimeException e) {
                LOG.atWarn().addKeyValue("reason", e.getClass().getSimpleName()).setCause(e).log("NOTARY lookup failed");
            }
        }
        if (out.isEmpty() && props.clients().notaryEmails() != null) {
            props.clients().notaryEmails().stream().filter(s -> s != null && !s.isBlank()).forEach(out::add);
        }
        return new ArrayList<>(out);
    }
}
