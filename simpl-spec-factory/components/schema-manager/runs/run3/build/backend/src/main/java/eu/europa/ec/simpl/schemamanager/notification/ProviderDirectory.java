package eu.europa.ec.simpl.schemamanager.notification;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import eu.europa.ec.simpl.schemamanager.config.CorrelationId;
import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Finds the Providers when an e-mail is sent (D25): pages through the participants of the Identity
 * Provider (GET /tier1/v2/participants) and keeps those with a usable contact e-mail and an enabled
 * identity attribute DATA_PROVIDER, APP_PROVIDER or INFRA_PROVIDER at the Authentication Provider
 * (GET /tier1/v2/participants/{participantId}/identityAttributes). Answers of both services are
 * validated like user input (OWA-API10): a participant without a valid id or e-mail is skipped.
 */
@Component
public class ProviderDirectory {

    static final Set<String> PROVIDER_ATTRIBUTES = Set.of("DATA_PROVIDER", "APP_PROVIDER", "INFRA_PROVIDER");
    private static final Logger LOG = LoggerFactory.getLogger(ProviderDirectory.class);
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]{1,64}@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final int MAX_PAGES = 1000;

    private final RestClient identityProvider;
    private final RestClient authenticationProvider;
    private final int pageSize;

    public ProviderDirectory(SchemaManagerProperties properties, RestClient.Builder builder) {
        SchemaManagerProperties.Notification notification = properties.notification();
        this.identityProvider =
                builder.clone().baseUrl(notification.identityProviderBaseUrl()).build();
        this.authenticationProvider = builder.clone()
                .baseUrl(notification.authenticationProviderBaseUrl())
                .build();
        this.pageSize = Math.max(1, Math.min(100, notification.participantPageSize()));
    }

    /**
     * Collects the e-mail addresses of all Providers.
     *
     * @return distinct addresses
     * @throws RestClientException when the Identity Provider cannot be read
     */
    public List<String> providerEmails() {
        Set<String> emails = new LinkedHashSet<>();
        for (Participant participant : participants()) {
            if (isUsable(participant) && isProvider(participant.id())) {
                emails.add(participant.contactEmail().trim());
            }
        }
        return new ArrayList<>(emails);
    }

    private List<Participant> participants() {
        List<Participant> all = new ArrayList<>();
        for (int page = 0; page < MAX_PAGES; page++) {
            int current = page;
            ParticipantPage response = identityProvider
                    .get()
                    .uri(uri -> uri.path("/participants")
                            .queryParam("page", current)
                            .queryParam("pageSize", pageSize)
                            .build())
                    .accept(MediaType.APPLICATION_JSON)
                    .header(CorrelationId.HEADER, CorrelationId.current())
                    .retrieve()
                    .body(ParticipantPage.class);
            if (response == null || response.items() == null || response.items().isEmpty()) {
                break;
            }
            all.addAll(response.items());
            boolean more = response.next() != null && !response.next().isBlank()
                    || response.total() != null && (long) (page + 1) * pageSize < response.total();
            if (!more) {
                break;
            }
        }
        return all;
    }

    private static boolean isUsable(Participant participant) {
        return participant != null
                && participant.id() != null
                && UUID_PATTERN.matcher(participant.id()).matches()
                && participant.contactEmail() != null
                && EMAIL.matcher(participant.contactEmail().trim()).matches();
    }

    private boolean isProvider(String participantId) {
        try {
            IdentityAttribute[] attributes = authenticationProvider
                    .get()
                    .uri("/participants/{participantId}/identityAttributes", participantId)
                    .accept(MediaType.APPLICATION_JSON)
                    .header(CorrelationId.HEADER, CorrelationId.current())
                    .retrieve()
                    .body(IdentityAttribute[].class);
            if (attributes == null) {
                return false;
            }
            for (IdentityAttribute attribute : attributes) {
                if (attribute != null
                        && Boolean.TRUE.equals(attribute.enabled())
                        && PROVIDER_ATTRIBUTES.contains(attribute.code())) {
                    return true;
                }
            }
            return false;
        } catch (RestClientException e) {
            LOG.warn("Could not read the identity attributes of participant {}", participantId, e);
            return false;
        }
    }

    /** A page of the Identity Provider participant list (ParticipantPagedResponse). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ParticipantPage(List<Participant> items, String next, Long total) {}

    /** A participant (only the fields used). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Participant(String id, String contactEmail) {}

    /** An identity attribute (only the fields used). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record IdentityAttribute(String code, Boolean enabled) {}
}
