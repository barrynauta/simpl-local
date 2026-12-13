package eu.europa.ec.simpl.schemamanager.api;

import java.util.Set;
import java.util.regex.Pattern;

/** The declared methods per path, for 405 answers given before Spring MVC sees the request. */
public final class AllowedMethods {

    /** Methods the firewall passes on to Spring MVC; any other method (OPTIONS and TRACE too) gets 405 here. */
    public static final Set<String> STANDARD = Set.of("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE");

    private static final Pattern SCHEMAS = Pattern.compile("^/schemas/?$");
    private static final Pattern SCHEMA = Pattern.compile("^/schemas/[^/]+/?$");
    private static final Pattern VERSIONS = Pattern.compile("^/schemas/[^/]+/versions/?$");
    private static final Pattern VERSION = Pattern.compile("^/schemas/[^/]+/[^/]+/?$");
    private static final Pattern WEBHOOKS = Pattern.compile("^/webhooks/?$");
    private static final Pattern WEBHOOK = Pattern.compile("^/webhooks/[^/]+/?$");

    private AllowedMethods() {}

    /**
     * @param path request path below the context path
     * @return the Allow header value, or null when the path is not an API resource
     */
    public static String forPath(String path) {
        if (path == null) {
            return null;
        }
        if (SCHEMAS.matcher(path).matches()
                || VERSIONS.matcher(path).matches()
                || WEBHOOKS.matcher(path).matches()) {
            return "GET, POST";
        }
        if (SCHEMA.matcher(path).matches()) {
            return "GET, PATCH";
        }
        if (VERSION.matcher(path).matches()) {
            return "GET";
        }
        if (WEBHOOK.matcher(path).matches()) {
            return "DELETE";
        }
        return null;
    }
}
