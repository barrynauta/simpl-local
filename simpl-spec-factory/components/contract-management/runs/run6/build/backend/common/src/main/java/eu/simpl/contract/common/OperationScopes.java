package eu.simpl.contract.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The role or API key scope of every operation, checked right after the credentials (D60, API-X01): a caller without
 * the role or key scope gets 403 before 404 path, 405, 406, 415, 413 and 400, so it learns nothing about the request.
 * On a path that exists with another method, 403 is answered only when the caller may use no operation of that path;
 * otherwise the request goes on and gets its 405.
 */
public final class OperationScopes {

    /** What an operation needs: one of the named API keys, or a user role (READ also allows WRITE users). */
    public record Access(Set<String> keys, String role) {

        public static Access key(String... names) {
            return new Access(Set.of(names), null);
        }

        public static Access read() {
            return new Access(Set.of(), Caller.READ);
        }

        public static Access write() {
            return new Access(Set.of(), Caller.WRITE);
        }

        boolean allows(Authentication auth) {
            if (!keys.isEmpty()) {
                return auth instanceof ApiKeyAuthentication key && keys.contains(key.keyName());
            }
            if (!Caller.isUser()) {
                return false;
            }
            return Caller.WRITE.equals(role)
                    ? Caller.hasAuthority(Caller.WRITE)
                    : Caller.hasAuthority(Caller.READ) || Caller.hasAuthority(Caller.WRITE);
        }
    }

    private record Rule(RequestMatcher path, RequestMatcher operation, Access access) {}

    private final List<Rule> rules = new ArrayList<>();
    private final PathPatternRequestMatcher.Builder matchers = PathPatternRequestMatcher.withDefaults();

    public OperationScopes add(HttpMethod method, String pattern, Access access) {
        rules.add(new Rule(matchers.matcher(pattern), matchers.matcher(method, pattern), access));
        return this;
    }

    /** True when the request may go on: its operation allows the caller, or (wrong method) some operation does. */
    boolean permits(HttpServletRequest request, Authentication auth) {
        boolean pathKnown = false;
        boolean anyAllowed = false;
        for (Rule rule : rules) {
            if (rule.operation().matches(request)) {
                return rule.access().allows(auth);
            }
            if (rule.path().matches(request)) {
                pathKnown = true;
                anyAllowed |= rule.access().allows(auth);
            }
        }
        return !pathKnown || anyAllowed;
    }

    /** The filter that answers 403; it runs after authentication, so a missing credential is still 401 first. */
    public OncePerRequestFilter filter(ProblemWriter writer) {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.isAuthenticated() && !permits(request, auth)) {
                    writer.write(ApiException.forbidden(), request, response);
                    return;
                }
                chain.doFilter(request, response);
            }
        };
    }
}
