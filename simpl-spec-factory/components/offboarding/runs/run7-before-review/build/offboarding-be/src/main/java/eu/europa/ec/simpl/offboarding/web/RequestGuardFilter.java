package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.web.RequestGuard.Refusal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Applies the order of D153 after the token and role checks: path (404), method (405 with Allow), media type (415),
 * size (413), Accept (406), path ids, query and body (400). Requests on the management port only reach the
 * management paths. Never reads servlet parameters (D161).
 */
public class RequestGuardFilter extends OncePerRequestFilter {
    public static final String REASON = "offboarding.reason";
    public static final String STATES = "offboarding.states";
    public static final String OPENAPI_PATH = "/v1/openapi.yaml";
    static final List<String> MANAGEMENT_PATHS = List.of("/health", "/metrics", "/test/clock");

    private final ProblemWriter problems;
    private final int managementPort;
    private final int maxBodyBytes;

    public RequestGuardFilter(ProblemWriter problems, int managementPort, int maxBodyBytes) {
        this.problems = problems;
        this.managementPort = managementPort;
        this.maxBodyBytes = maxBodyBytes;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (request.getLocalPort() == managementPort) {
            if (MANAGEMENT_PATHS.stream().anyMatch(p -> path.equals(p) || path.startsWith(p + "/"))) {
                chain.doFilter(request, response);
            } else {
                problems.write(request, response, ProblemType.RESOURCE_NOT_FOUND, "The path does not exist");
            }
            return;
        }
        if (OPENAPI_PATH.equals(path) && "GET".equals(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        Optional<Routes.Match> match = Routes.match(path);
        if (match.isEmpty()) {
            problems.write(request, response, ProblemType.RESOURCE_NOT_FOUND, "The path does not exist");
            return;
        }
        Routes.Route route = match.get().route();
        if (!route.methods().contains(request.getMethod())) {
            response.setHeader("Allow", route.allow());
            problems.write(request, response, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path");
            return;
        }
        Refusal refusal = check(request, match.get());
        if (refusal != null) {
            problems.write(request, response, refusal.type(), refusal.detail());
            return;
        }
        chain.doFilter(request, response);
    }

    private Refusal check(HttpServletRequest request, Routes.Match match) throws IOException {
        boolean withBody = "POST".equals(request.getMethod()) && match.route().body();
        boolean bodySent = request.getContentLengthLong() > 0 || request.getHeader("Transfer-Encoding") != null;
        if (withBody && bodySent) {
            Refusal media = RequestGuard.mediaType(request.getContentType());
            if (media != null) {
                return media;
            }
            if (request.getContentLengthLong() > maxBodyBytes) {
                return tooLarge();
            }
        }
        // D161: only an operation that reads query parameters is affected (the list read)
        if (!(withBody && bodySent)
                && "listForcedOffboardingRequests".equals(match.route().operation(request.getMethod()))) {
            Refusal unreadable = RequestGuard.unreadableContentType(request.getContentType());
            if (unreadable != null) {
                return unreadable;
            }
        }
        byte[] body = withBody && bodySent ? readBody(request) : null;
        if (body != null && body.length > maxBodyBytes) {
            return tooLarge();
        }
        Refusal refusal = RequestGuard.accept(Collections.list(request.getHeaders("Accept")));
        if (refusal == null) {
            refusal = RequestGuard.pathIds(match.ids(), idNames(match));
        }
        if (refusal == null) {
            refusal = query(request, match);
        }
        if (refusal == null && withBody) {
            Refusal[] holder = new Refusal[1];
            request.setAttribute(REASON, RequestGuard.reason(body, holder));
            refusal = holder[0];
        }
        return refusal;
    }

    private Refusal query(HttpServletRequest request, Routes.Match match) {
        List<RequestGuard.Param> params = RequestGuard.query(request.getQueryString());
        if (params == null) {
            return new Refusal(ProblemType.INVALID_INPUT, "The query string cannot be read");
        }
        if ("listForcedOffboardingRequests".equals(match.route().operation(request.getMethod()))) {
            Set<RequestState> states = RequestGuard.states(params);
            if (states == null) {
                return new Refusal(
                        ProblemType.INVALID_INPUT,
                        "Query parameter 'states' must hold distinct values of PENDING, CONFIRMED, CANCELLED, EXPIRED");
            }
            request.setAttribute(STATES, states);
        }
        return null;
    }

    private static List<String> idNames(Routes.Match match) {
        String path = match.route().pattern().pattern();
        if (path.contains("offboardings/")) {
            return List.of("participantId", "offboardingId");
        }
        return List.of("participantId", "requestId");
    }

    private byte[] readBody(HttpServletRequest request) throws IOException {
        try (InputStream in = request.getInputStream()) {
            return in.readNBytes(maxBodyBytes + 1);
        }
    }

    private static Refusal tooLarge() {
        return new Refusal(ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
    }
}
