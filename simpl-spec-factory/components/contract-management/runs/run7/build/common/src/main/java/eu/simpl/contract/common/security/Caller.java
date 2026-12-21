package eu.simpl.contract.common.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;

/** The authenticated caller of a request: a service with an API key or a user with a token. */
public record Caller(Auth kind, String keyName, String subject, Set<String> roles) {
    public static final String ATTR = "cm.caller";
    public static final String READ = "CONTRACT_READ";
    public static final String WRITE = "CONTRACT_WRITE";

    public static Caller of(HttpServletRequest request) {
        Object c = request.getAttribute(ATTR);
        return c instanceof Caller caller ? caller : new Caller(Auth.PUBLIC, null, null, Set.of());
    }

    public boolean canWrite() {
        return kind == Auth.BEARER && roles.contains(WRITE);
    }
}
