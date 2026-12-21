package eu.simpl.contract.common;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;

/**
 * The authenticated caller of a request (D26).
 *
 * @param keyName API key caller name, null for a user
 * @param user user name (preferred_username), null for a service
 * @param roles realm roles of a user
 */
public record Caller(String keyName, String user, Set<String> roles) {

    public static final String ATTRIBUTE = Caller.class.getName();
    public static final String READ_ROLE = "CONTRACT_READ";
    public static final String WRITE_ROLE = "CONTRACT_WRITE";

    public boolean canWrite() {
        return keyName == null && roles.contains(WRITE_ROLE);
    }

    public boolean canRead() {
        return keyName == null && (roles.contains(READ_ROLE) || roles.contains(WRITE_ROLE));
    }

    /**
     * Returns the caller the gate stored on the request.
     *
     * @param request the request
     * @return the caller, a service caller without name when absent
     */
    public static Caller of(HttpServletRequest request) {
        Object value = request.getAttribute(ATTRIBUTE);
        return value instanceof Caller caller ? caller : new Caller("unknown", null, Set.of());
    }
}
