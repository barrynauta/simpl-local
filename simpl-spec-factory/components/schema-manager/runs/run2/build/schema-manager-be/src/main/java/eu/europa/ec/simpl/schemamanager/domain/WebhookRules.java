package eu.europa.ec.simpl.schemamanager.domain;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Rules of a webhook subscription request (D29). */
public final class WebhookRules {

    /** Detail of an invalid target URL (OpenAPI example). */
    public static final String INVALID_TARGET_URL = "The targetUrl is invalid or malformed.";

    /** Longest target URL accepted (NFR-04). */
    public static final int MAX_URL_LENGTH = 2048;

    private WebhookRules() {}

    /**
     * Checks and normalises a target URL: absolute, scheme http or https, with a host. The URL is
     * not called (D29).
     *
     * @param rawUrl the URL as sent
     * @return the normalised URL
     * @throws InvalidRequestException when the URL is not acceptable
     */
    public static String normaliseTargetUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank() || rawUrl.length() > MAX_URL_LENGTH) {
            throw new InvalidRequestException(INVALID_TARGET_URL);
        }
        URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException e) {
            throw new InvalidRequestException(INVALID_TARGET_URL);
        }
        String scheme = uri.getScheme() == null ? null : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!uri.isAbsolute() || !("http".equals(scheme) || "https".equals(scheme))) {
            throw new InvalidRequestException(INVALID_TARGET_URL);
        }
        String host = uri.getHost();
        if (host == null || host.isBlank() || uri.getRawAuthority() == null) {
            throw new InvalidRequestException(INVALID_TARGET_URL);
        }
        int port = uri.getPort();
        boolean defaultPort =
                port == -1 || ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
        String path = uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
        StringBuilder normalised =
                new StringBuilder().append(scheme).append("://").append(host.toLowerCase(Locale.ROOT));
        if (!defaultPort) {
            normalised.append(':').append(port);
        }
        normalised.append(path);
        if (uri.getRawQuery() != null) {
            normalised.append('?').append(uri.getRawQuery());
        }
        return normalised.toString();
    }

    /**
     * Checks the events of a subscription: at least one, no duplicates, only known types.
     *
     * @param rawEvents events as sent
     * @return the event types in the order sent
     * @throws InvalidRequestException when the list is empty or has a duplicate
     * @throws UnsupportedEventTypeException when a value is not an event type
     */
    public static List<SchemaEventType> parseEvents(List<String> rawEvents) {
        if (rawEvents == null || rawEvents.isEmpty()) {
            throw new InvalidRequestException("At least one event type is required in events.");
        }
        Set<String> seen = new LinkedHashSet<>();
        List<SchemaEventType> events = new ArrayList<>();
        for (String raw : rawEvents) {
            if (raw == null) {
                throw new InvalidRequestException("An event type must not be null.");
            }
            SchemaEventType type =
                    SchemaEventType.fromWireName(raw).orElseThrow(() -> new UnsupportedEventTypeException(raw));
            if (!seen.add(raw)) {
                throw new InvalidRequestException("The event type '" + raw + "' is listed more than once.");
            }
            events.add(type);
        }
        return events;
    }

    /**
     * The webhook id: a name-based UUID of the normalised URL and the sorted set of events (D29).
     *
     * @param normalisedUrl normalised target URL
     * @param events the events
     * @return the id
     */
    public static UUID webhookId(String normalisedUrl, List<SchemaEventType> events) {
        TreeSet<String> sorted = new TreeSet<>();
        events.forEach(e -> sorted.add(e.wireName()));
        String key = normalisedUrl + "|" + String.join(",", sorted);
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }
}
