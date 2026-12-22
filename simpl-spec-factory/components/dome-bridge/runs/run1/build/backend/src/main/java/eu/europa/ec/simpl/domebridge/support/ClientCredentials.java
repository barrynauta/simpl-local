package eu.europa.ec.simpl.domebridge.support;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** The parts of an OAuth 2.0 client credentials request (RFC 6749, sections 2.3.1 and 4.4). */
public final class ClientCredentials {

    public static final String MEDIA_TYPE = "application/x-www-form-urlencoded";
    public static final String CLIENT_CREDENTIALS = "grant_type=client_credentials";

    private ClientCredentials() {}

    /** The HTTP Basic header of a client; both parts are form encoded first, as RFC 6749 asks. */
    public static String basic(String clientId, String clientSecret) {
        String pair = encode(clientId) + ":" + encode(clientSecret);
        return "Basic " + Base64.getEncoder().encodeToString(pair.getBytes(StandardCharsets.UTF_8));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
