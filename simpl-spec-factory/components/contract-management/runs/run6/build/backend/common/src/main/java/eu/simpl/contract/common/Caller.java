package eu.simpl.contract.common;

import java.util.Arrays;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Role and key checks of D26 and D50, called after the request is validated (D28: 400 before 403). */
public final class Caller {

    public static final String READ = "ROLE_CONTRACT_READ";
    public static final String WRITE = "ROLE_CONTRACT_WRITE";

    private Caller() {}

    public static void requireRead() {
        if (!isUser() || !(hasAuthority(READ) || hasAuthority(WRITE))) {
            throw ApiException.forbidden();
        }
    }

    public static void requireWrite() {
        if (!isUser() || !hasAuthority(WRITE)) {
            throw ApiException.forbidden();
        }
    }

    public static boolean canWrite() {
        return isUser() && hasAuthority(WRITE);
    }

    public static void requireKey(String... names) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof ApiKeyAuthentication key) || !Arrays.asList(names).contains(key.keyName())) {
            throw ApiException.forbidden();
        }
    }

    static boolean isUser() {
        return SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken;
    }

    static boolean hasAuthority(String name) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> name.equals(a.getAuthority()));
    }
}
