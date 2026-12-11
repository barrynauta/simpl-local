package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Identity Provider tier1 v2: creates the participant on approval (D17). */
@Component
public class IdentityProviderClient {

    static final String NAME = "Identity Provider";

    private final RestClient client;

    public IdentityProviderClient(RestClient.Builder builder, OnboardingProperties props) {
        var d = props.dependencies();
        this.client = Http.client(builder, d.identityProviderUrl(), d.connectTimeout(), d.readTimeout());
    }

    /**
     * Creates a participant.
     *
     * @return the participant id
     */
    public UUID createParticipant(
            String organization,
            String contactEmail,
            String applicantId,
            String applicantEmail,
            String participantType) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("organization", organization);
        body.put("contactEmail", contactEmail);
        if (applicantId != null && isUuid(applicantId)) {
            body.put("applicantId", applicantId);
        }
        if (applicantEmail != null) {
            body.put("applicantEmail", applicantEmail);
        }
        if (participantType != null) {
            // E6 lists participantType in the create body; the IdP schema does not forbid extra fields.
            body.put("participantType", participantType);
        }
        body.put("isAuthority", false);
        Map<?, ?> answer = Http.call(
                NAME,
                () -> client.post()
                        .uri("/tier1/v2/participants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(Map.class));
        Object id = answer == null ? null : answer.get("id");
        if (id == null) {
            throw new DependencyException(NAME);
        }
        try {
            return UUID.fromString(id.toString());
        } catch (IllegalArgumentException e) {
            throw new DependencyException(NAME);
        }
    }

    private static boolean isUuid(String s) {
        try {
            UUID.fromString(s);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
