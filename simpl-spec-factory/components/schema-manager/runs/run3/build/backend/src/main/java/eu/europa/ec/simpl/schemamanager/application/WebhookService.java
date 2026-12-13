package eu.europa.ec.simpl.schemamanager.application;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import eu.europa.ec.simpl.schemamanager.store.WebhookRepository;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Webhook subscriptions (D29): subscribe, list and delete. */
@Service
public class WebhookService {

    static final String INVALID_URL = "The targetUrl is invalid or malformed.";
    static final int MAX_URL_LENGTH = 2048;
    private static final java.util.regex.Pattern UUID_PATTERN =
            java.util.regex.Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Logger LOG = LoggerFactory.getLogger(WebhookService.class);

    private final WebhookRepository repository;
    private final Clock clock;

    public WebhookService(WebhookRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Creates a subscription.
     *
     * @param targetUrl the target URL as sent
     * @param events the event types, already checked for known values and duplicates
     * @return the subscription
     * @throws ProblemException 400 for a bad URL, 409 when the same URL and events are subscribed
     */
    public Webhook subscribe(String targetUrl, List<SchemaEventType> events) {
        String normalised = normalise(targetUrl);
        String webhookId = webhookId(normalised, events);
        Webhook webhook = new Webhook(webhookId, targetUrl, events, 0);
        if (!repository.create(webhook, Instant.now(clock))) {
            throw ProblemException.conflict("Webhook with the same targetUrl and events already exists.");
        }
        LOG.info("Created webhook {} for events {}", webhookId, events);
        return webhook;
    }

    /**
     * Lists all subscriptions.
     *
     * @return the subscriptions
     */
    public List<Webhook> list() {
        return repository.findAll();
    }

    /**
     * Deletes a subscription.
     *
     * @param webhookId the id
     * @throws ProblemException 404 for an unknown id
     */
    public void delete(String webhookId) {
        if (webhookId == null || !UUID_PATTERN.matcher(webhookId).matches() || !repository.delete(webhookId)) {
            throw ProblemException.notFound("Webhook with id '" + webhookId + "' was not found");
        }
        LOG.info("Deleted webhook {}", webhookId);
    }

    /**
     * Checks and normalises a target URL: absolute, scheme http or https, with a host (D29). The
     * scheme and host are lower case, the default port and an empty path are normalised.
     *
     * @param targetUrl the URL
     * @return the normalised URL
     * @throws ProblemException 400 when the URL is not acceptable
     */
    static String normalise(String targetUrl) {
        if (targetUrl == null || targetUrl.isBlank() || targetUrl.length() > MAX_URL_LENGTH) {
            throw ProblemException.badRequest(INVALID_URL);
        }
        URI uri;
        try {
            uri = new URI(targetUrl.trim()).normalize();
        } catch (URISyntaxException e) {
            throw ProblemException.badRequest(INVALID_URL);
        }
        String scheme = uri.getScheme() == null ? null : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!uri.isAbsolute() || !("http".equals(scheme) || "https".equals(scheme))) {
            throw ProblemException.badRequest(INVALID_URL);
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw ProblemException.badRequest(INVALID_URL);
        }
        int port = uri.getPort();
        boolean defaultPort =
                port == -1 || "http".equals(scheme) && port == 80 || "https".equals(scheme) && port == 443;
        String path = uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        return scheme + "://" + uri.getHost().toLowerCase(Locale.ROOT) + (defaultPort ? "" : ":" + port) + path + query;
    }

    static String webhookId(String normalisedUrl, List<SchemaEventType> events) {
        String key = normalisedUrl + "|"
                + String.join(",", events.stream().map(Enum::name).sorted().toList());
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
