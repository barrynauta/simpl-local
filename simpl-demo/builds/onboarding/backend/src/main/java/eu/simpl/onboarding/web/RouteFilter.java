package eu.simpl.onboarding.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Matches the request against the decided contract before anything else: an unknown path answers 404 and a method
 * the contract does not declare for the path answers 405 with an Allow header (D62). The matched route is stored
 * as a request attribute for the role check and the body checks.
 */
public class RouteFilter extends OncePerRequestFilter {

    private final int apiPort;

    public RouteFilter(int apiPort) {
        this.apiPort = apiPort;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getLocalPort() != apiPort && apiPort > 0;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        SecurityHeaders.apply(response);
        String path = request.getRequestURI().substring(request.getContextPath().length());
        Optional<RouteTable.Match> match = RouteTable.match(path);
        if (match.isEmpty()) {
            ProblemWriter.write(response, ProblemType.RESOURCE_NOT_FOUND, "No resource exists at this path");
            return;
        }
        Optional<Route> route = match.get().forMethod(request.getMethod());
        if (route.isEmpty() && CorsPreflight.isPreflight(request)) {
            chain.doFilter(request, response);
            return;
        }
        if (route.isEmpty()) {
            response.setHeader("Allow", match.get().allowHeader());
            ProblemWriter.write(
                    response,
                    ProblemType.METHOD_NOT_ALLOWED,
                    "Method " + request.getMethod() + " is not allowed on this resource");
            return;
        }
        request.setAttribute(Route.ATTRIBUTE, route.get());
        chain.doFilter(request, response);
    }
}
