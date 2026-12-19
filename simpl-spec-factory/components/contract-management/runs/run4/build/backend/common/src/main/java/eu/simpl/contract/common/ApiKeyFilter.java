package eu.simpl.contract.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates the X-Api-Key header (D26, D28). On an API key operation a missing or unknown key answers 401 at
 * once, also when the caller sends a user token instead (D24, SIMPL-34633 AC2); the token is not looked at there. On a
 * user-facing operation the bearer token wins; a valid key alone is authenticated so that the operation answers 403
 * (D50), an unknown key answers 401.
 */
public class ApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Api-Key";
    private final ApiKeyRegistry registry;
    private final ProblemWriter writer;
    private final RequestMatcher userOperations;

    public ApiKeyFilter(ApiKeyRegistry registry, ProblemWriter writer, RequestMatcher userOperations) {
        this.registry = registry;
        this.writer = writer;
        this.userOperations = userOperations;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.endsWith("/health") || uri.contains("/actuator/") || uri.endsWith(".yaml");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String presented = request.getHeader(HEADER);
        boolean userOperation = userOperations.matches(request);
        if (userOperation && (presented == null || request.getHeader(HttpHeaders.AUTHORIZATION) != null)) {
            chain.doFilter(request, response);
            return;
        }
        Optional<String> name = presented == null ? Optional.empty() : registry.nameOf(presented);
        if (name.isEmpty()) {
            writer.write(SecuritySupport.unauthorized(), request, response);
            return;
        }
        SecurityContextHolder.getContext().setAuthentication(new ApiKeyAuthentication(name.get()));
        chain.doFilter(userOperation ? request : new WithoutAuthorization(request), response);
    }

    /** Hides a bearer token on an API key operation, so the key decides (D26). */
    static final class WithoutAuthorization extends HttpServletRequestWrapper {

        WithoutAuthorization(HttpServletRequest request) {
            super(request);
        }

        private static boolean hidden(String name) {
            return HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name);
        }

        @Override
        public String getHeader(String name) {
            return hidden(name) ? null : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            return hidden(name) ? Collections.emptyEnumeration() : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = Collections.list(super.getHeaderNames());
            names.removeIf(WithoutAuthorization::hidden);
            return Collections.enumeration(names);
        }
    }
}
