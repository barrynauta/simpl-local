package eu.simpl.contract.common.web;

import eu.simpl.contract.common.security.ApiKeyRegistry;
import eu.simpl.contract.common.security.Caller;
import eu.simpl.contract.common.security.TokenAuthenticator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Answers the checks of D60 (API-X01) and D63 in their order, before any controller runs: 401
 * credentials, 403 role or key scope, 404 unknown path, 405 undeclared method (with Allow), 406 Accept,
 * 415 Content-Type (D61), 413 size. Validation (400), unknown objects (404) and state (409) follow in
 * the controllers.
 */
public class GateFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "X-Api-Key";

    private final RouteTable routes;
    private final ApiKeyRegistry keys;
    private final TokenAuthenticator tokens;
    private final ProblemResponder problems;
    private final List<String> openPaths;

    public GateFilter(
            RouteTable routes,
            ApiKeyRegistry keys,
            TokenAuthenticator tokens,
            ProblemResponder problems,
            List<String> openPaths) {
        this.routes = routes;
        this.keys = keys;
        this.tokens = tokens;
        this.problems = problems;
        this.openPaths = List.copyOf(openPaths);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return openPaths.stream().anyMatch(open -> path.equals(open) || path.startsWith(open + "/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            HttpServletRequest checked = check(request);
            chain.doFilter(checked, response);
        } catch (ApiException problem) {
            problems.write(request, response, problem);
        }
    }

    HttpServletRequest check(HttpServletRequest request) {
        Caller caller = authenticate(request);
        request.setAttribute(RequestAttributes.CALLER, caller);
        List<RouteTable.Match> matches = routes.match(request.getRequestURI());
        Optional<RouteTable.Match> match = RouteTable.forMethod(matches, request.getMethod());
        if (match.isPresent()) {
            request.setAttribute(
                    RequestAttributes.OPERATION, match.get().route().operationId());
            request.setAttribute(RequestAttributes.PATH_VARIABLES, match.get().variables());
            authorise(caller, match.get().route());
            return checkRequestShape(request, match.get().route());
        }
        if (matches.isEmpty()) {
            throw ApiException.notFound("No operation exists at this path");
        }
        request.setAttribute(RequestAttributes.PATH_VARIABLES, matches.get(0).variables());
        throw new ApiException(
                ProblemType.METHOD_NOT_ALLOWED,
                "Method not allowed",
                List.of(),
                Map.of("Allow", RouteTable.allow(matches)));
    }

    private Caller authenticate(HttpServletRequest request) {
        String apiKey = request.getHeader(API_KEY_HEADER);
        if (apiKey != null) {
            return keys.nameOf(apiKey).map(Caller::apiKey).orElseThrow(GateFilter::unauthorized);
        }
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return tokens.authenticate(authorization.substring(7).trim()).orElseThrow(GateFilter::unauthorized);
        }
        throw unauthorized();
    }

    static ApiException unauthorized() {
        return new ApiException(ProblemType.UNAUTHORIZED, "Missing or invalid credentials");
    }

    static void authorise(Caller caller, Route route) {
        // D26/D24: an operation is protected by one credential type. A credential of the
        // other type is not a credential for this operation at all, so it is 401, not 403.
        // A valid credential of the right type without the scope or role stays 403 (D50).
        boolean rightType = route.access() == Route.Access.API_KEY ? !caller.isUser() : caller.isUser();
        if (!rightType) {
            throw unauthorized();
        }
        boolean allowed =
                switch (route.access()) {
                    case API_KEY -> !caller.isUser() && route.apiKeys().contains(caller.keyName());
                    case USER_READ -> caller.canRead();
                    case USER_WRITE -> caller.canWrite();
                };
        if (!allowed) {
            throw ApiException.forbidden();
        }
    }

    private static HttpServletRequest checkRequestShape(HttpServletRequest request, Route route) {
        checkAccept(request, route);
        boolean hasBody = request.getContentLengthLong() > 0 || request.getHeader("Transfer-Encoding") != null;
        if (route.body() == Route.BodyKind.NONE || !hasBody) {
            return request;
        }
        checkContentType(request.getContentType(), route.body());
        if (request.getContentLengthLong() > route.maxBodyBytes()) {
            throw tooLarge();
        }
        return new LimitedBodyRequest(request, route.maxBodyBytes());
    }

    static ApiException tooLarge() {
        return new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The request body is larger than allowed");
    }

    static void checkAccept(HttpServletRequest request, Route route) {
        List<String> values = Collections.list(request.getHeaders("Accept"));
        if (values.isEmpty() || route.produces().isEmpty()) {
            return;
        }
        List<MediaType> accepted;
        try {
            accepted = MediaType.parseMediaTypes(values);
        } catch (InvalidMediaTypeException e) {
            throw notAcceptable();
        }
        if (accepted.isEmpty()) {
            return;
        }
        boolean ok = accepted.stream().anyMatch(a -> route.produces().stream()
                .anyMatch(p -> a.isCompatibleWith(p) && a.getQualityValue() > 0));
        if (!ok) {
            throw notAcceptable();
        }
    }

    private static ApiException notAcceptable() {
        return new ApiException(ProblemType.NOT_ACCEPTABLE, "The requested media type is not available");
    }

    static void checkContentType(String contentType, Route.BodyKind kind) {
        MediaType expected =
                kind == Route.BodyKind.MULTIPART ? MediaType.MULTIPART_FORM_DATA : MediaType.APPLICATION_JSON;
        if (contentType == null || contentType.isBlank()) {
            throw unsupported();
        }
        try {
            MediaType actual = MediaType.parseMediaType(contentType);
            if (!actual.getType().equalsIgnoreCase(expected.getType())
                    || !actual.getSubtype().equalsIgnoreCase(expected.getSubtype())) {
                throw unsupported();
            }
        } catch (InvalidMediaTypeException e) {
            throw unsupported();
        }
    }

    private static ApiException unsupported() {
        return new ApiException(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request Content-Type is not supported");
    }
}
