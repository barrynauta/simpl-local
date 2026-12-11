package eu.europa.ec.simpl.onboarding.security;

import eu.europa.ec.simpl.onboarding.error.ProblemType;
import eu.europa.ec.simpl.onboarding.error.Problems;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/** Puts the caller of every API call in a request attribute; answers 401 when the call has no usable bearer token. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class CallerFilter extends OncePerRequestFilter {

    public static final String ATTRIBUTE = Caller.class.getName();

    private final JsonMapper json;

    public CallerFilter(JsonMapper json) {
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return isPublic(path, request.getMethod());
    }

    static boolean isPublic(String path, String method) {
        return path.startsWith("/actuator")
                || path.equals("/error")
                || path.startsWith("/openapi/")
                || path.equals("/v1/openapi.yaml")
                || path.equals("/v1/info/version")
                || ("GET".equals(method) && path.equals("/v1/participantTypes"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        Caller caller = null;
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            try {
                caller = TokenDecoder.decode(header.substring(7).trim());
            } catch (IllegalArgumentException e) {
                caller = null;
            }
        }
        if (caller == null) {
            ProblemDetail p =
                    Problems.of(ProblemType.UNAUTHORIZED, 401, "Unauthorized", "A valid bearer token is required");
            response.setStatus(401);
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(json.writeValueAsString(p));
            return;
        }
        request.setAttribute(ATTRIBUTE, caller);
        chain.doFilter(request, response);
    }
}
