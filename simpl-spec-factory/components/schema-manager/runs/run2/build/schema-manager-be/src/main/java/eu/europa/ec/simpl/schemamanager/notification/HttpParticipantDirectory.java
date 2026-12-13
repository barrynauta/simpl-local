package eu.europa.ec.simpl.schemamanager.notification;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Reads the participants from the Identity Provider (paged) and their identity attributes from the
 * Authentication Provider. The answers are validated like user input (OWA-API10): a participant
 * without an id, without a well-formed e-mail or with unreadable attributes is skipped. The
 * interfaces are written down in INTERFACES.md.
 */
public class HttpParticipantDirectory implements ParticipantDirectory {

    private static final Logger LOG = LoggerFactory.getLogger(HttpParticipantDirectory.class);
    private static final Set<String> PROVIDER_ATTRIBUTES = Set.of("DATA_PROVIDER", "APP_PROVIDER", "INFRA_PROVIDER");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]{1,64}@[^@\\s]{1,255}\\.[^@\\s]{1,63}$");
    private static final Pattern PARTICIPANT_ID = Pattern.compile("^[A-Za-z0-9._-]{1,128}$");

    private final RestClient identityProvider;
    private final RestClient authenticationProvider;
    private final int pageSize;
    private final int maxPages;

    /**
     * @param identityProvider client with the Identity Provider base URL
     * @param authenticationProvider client with the Authentication Provider base URL
     * @param pageSize participants per page
     * @param maxPages most pages read (NFR-05)
     */
    public HttpParticipantDirectory(
            RestClient identityProvider, RestClient authenticationProvider, int pageSize, int maxPages) {
        this.identityProvider = identityProvider;
        this.authenticationProvider = authenticationProvider;
        this.pageSize = pageSize;
        this.maxPages = maxPages;
    }

    @Override
    public List<String> providerEmails() {
        Set<String> emails = new LinkedHashSet<>();
        int page = 0;
        int totalPages = 1;
        while (page < totalPages && page < maxPages) {
            JsonNode body = fetchPage(page);
            totalPages = body.path("totalPages").asInt(0);
            for (JsonNode participant : body.path("content")) {
                providerEmail(participant).ifPresent(emails::add);
            }
            page++;
        }
        return new ArrayList<>(emails);
    }

    private JsonNode fetchPage(int page) {
        JsonNode body = identityProvider
                .get()
                .uri(uri -> uri.path("/participants")
                        .queryParam("page", page)
                        .queryParam("size", pageSize)
                        .build())
                .retrieve()
                .body(JsonNode.class);
        if (body == null || !body.path("content").isArray()) {
            throw new IllegalStateException("The Identity Provider answered without a participant list");
        }
        return body;
    }

    private java.util.Optional<String> providerEmail(JsonNode participant) {
        String id = participant.path("id").asText("");
        String email = participant.path("contactEmail").asText("");
        if (!PARTICIPANT_ID.matcher(id).matches() || !EMAIL.matcher(email).matches()) {
            return java.util.Optional.empty();
        }
        try {
            JsonNode attributes = authenticationProvider
                    .get()
                    .uri("/participants/{id}/identity-attributes", id)
                    .retrieve()
                    .body(JsonNode.class);
            if (attributes != null && attributes.isArray()) {
                for (JsonNode attribute : attributes) {
                    if (PROVIDER_ATTRIBUTES.contains(attribute.path("code").asText())
                            && attribute.path("enabled").asBoolean(false)) {
                        return java.util.Optional.of(email);
                    }
                }
            }
        } catch (RestClientException e) {
            LOG.atWarn()
                    .addKeyValue("participantId", id)
                    .addKeyValue("reason", e.getMessage())
                    .log("Could not read the identity attributes of a participant; it is skipped");
        }
        return java.util.Optional.empty();
    }
}
