package eu.simpl.contract.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Serves GET /health and GET {base}/health (E1, D52) from the actuator health endpoint, without
 * credentials and without component details. Other methods on these paths answer 405.
 */
public class HealthForwardFilter extends OncePerRequestFilter {

    private final Set<String> paths;
    private final ProblemResponder problems;

    public HealthForwardFilter(String basePath, ProblemResponder problems) {
        this.paths = Set.of("/health", basePath + "/health");
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!paths.contains(request.getRequestURI())) {
            chain.doFilter(request, response);
            return;
        }
        request.setAttribute(RequestAttributes.OPERATION, "health");
        if (!"GET".equals(request.getMethod())) {
            problems.write(
                    request,
                    response,
                    new ApiException(
                            ProblemType.METHOD_NOT_ALLOWED,
                            "Method not allowed",
                            java.util.List.of(),
                            java.util.Map.of("Allow", "GET")));
            return;
        }
        request.getRequestDispatcher("/actuator/health").forward(request, response);
    }
}
