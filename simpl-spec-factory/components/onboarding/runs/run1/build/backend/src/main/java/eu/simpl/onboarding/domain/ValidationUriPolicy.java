package eu.simpl.onboarding.domain;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/**
 * Restricts the URL a content check rule calls (decision D22, rules OWA-API7 and OWASP-11): https only, no user
 * information, host on the allow list. An empty allow list means no content check rule can be saved.
 */
public final class ValidationUriPolicy {

    private ValidationUriPolicy() {}

    /**
     * Checks a validationUri.
     *
     * @param value the URI text
     * @param allowedHosts the allowed host names, lower case
     * @return true when the URI may be called
     */
    public static boolean isAllowed(String value, Set<String> allowedHosts) {
        if (value == null || value.isBlank() || allowedHosts.isEmpty()) {
            return false;
        }
        try {
            URI uri = new URI(value);
            if (!uri.isAbsolute() || !"https".equalsIgnoreCase(uri.getScheme())) {
                return false;
            }
            if (uri.getRawUserInfo() != null || uri.getHost() == null) {
                return false;
            }
            return allowedHosts.contains(uri.getHost().toLowerCase(Locale.ROOT));
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
