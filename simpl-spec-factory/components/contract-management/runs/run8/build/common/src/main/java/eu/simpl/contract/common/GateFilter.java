package eu.simpl.contract.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The gate of every request: credentials, route, method, role or key scope, Accept, Content-Type, size and query
 * parameters, in the order of D60 and D63 (API-X01). The controllers then check the body (400), the object (404)
 * and its state (409).
 */
public class GateFilter extends OncePerRequestFilter {

    public static final String OPERATION_ATTRIBUTE = "eu.simpl.contract.operation";
    public static final String API_KEY_HEADER = "X-Api-Key";

    private final List<Route> routes;
    private final ApiKeys apiKeys;
    private final JwtDecoder jwtDecoder;
    private final ProblemWriter problems;

    public GateFilter(List<Route> routes, ApiKeys apiKeys, JwtDecoder jwtDecoder, ProblemWriter problems) {
        this.routes = List.copyOf(routes);
        this.apiKeys = apiKeys;
        this.jwtDecoder = jwtDecoder;
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            Route route = check(request);
            request.setAttribute(OPERATION_ATTRIBUTE, route.operationId());
            chain.doFilter(new LimitedRequest(request, route.maxBody()), response);
        } catch (ApiException e) {
            problems.write(request, response, e);
        }
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return true;
    }

    Route check(HttpServletRequest request) {
        String path = request.getRequestURI();
        List<Route> onPath = routes.stream().filter(r -> r.matchesPath(path)).toList();
        boolean publicPath = !onPath.isEmpty() && onPath.stream().allMatch(r -> r.access() == Access.PUBLIC);
        Caller caller = publicPath ? null : authenticate(request, expectedKind(request, onPath));
        if (onPath.isEmpty()) {
            throw ApiException.notFound("No resource at this path");
        }
        Route route = onPath.stream()
                .filter(r -> r.method().equals(request.getMethod()))
                .findFirst()
                .orElseThrow(() -> methodNotAllowed(onPath));
        if (caller != null) {
            authorise(route, caller);
            request.setAttribute(Caller.ATTRIBUTE, caller);
        }
        checkAccept(request, route);
        checkContentType(request, route);
        checkSize(request, route);
        checkQuery(request, route);
        return route;
    }

    /** The kind of credential an operation takes (D26): an API key for services, a bearer token for users. */
    enum Kind {
        KEY,
        USER,
        ANY
    }

    /**
     * The credential kind of the addressed operation. When the method is not declared, the kind shared by all
     * operations on the path is used; an unknown path or a path with mixed kinds takes either kind.
     */
    private static Kind expectedKind(HttpServletRequest request, List<Route> onPath) {
        List<Route> addressed = onPath.stream()
                .filter(r -> r.method().equals(request.getMethod()))
                .toList();
        List<Route> basis = addressed.isEmpty() ? onPath : addressed;
        Set<Kind> kinds = new HashSet<>();
        basis.stream()
                .filter(r -> r.access() != Access.PUBLIC)
                .forEach(r -> kinds.add(r.access() == Access.KEY ? Kind.KEY : Kind.USER));
        return kinds.size() == 1 ? kinds.iterator().next() : Kind.ANY;
    }

    /**
     * Authenticates with the credential kind of the operation (D26). A credential of the other kind is not a
     * credential for this operation, so a caller who sends only that gets 401 (OWA-API2), not 403. A valid
     * credential of the right kind without the role or key scope gets 403 later (D50, D60).
     */
    private Caller authenticate(HttpServletRequest request, Kind kind) {
        String key = request.getHeader(API_KEY_HEADER);
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (kind == Kind.KEY) {
            authorization = null;
        } else if (kind == Kind.USER) {
            key = null;
        }
        if (authorization != null) {
            if (!authorization.regionMatches(true, 0, "Bearer ", 0, 7) || jwtDecoder == null) {
                throw ApiException.unauthorized();
            }
            return userOf(authorization.substring(7).trim());
        }
        if (key != null) {
            return apiKeys.callerOf(key)
                    .map(name -> new Caller(name, null, Set.of()))
                    .orElseThrow(ApiException::unauthorized);
        }
        throw ApiException.unauthorized();
    }

    private Caller userOf(String token) {
        try {
            Jwt jwt = jwtDecoder.decode(token);
            return new Caller(null, jwt.getClaimAsString("preferred_username"), rolesOf(jwt));
        } catch (JwtException | IllegalArgumentException e) {
            throw ApiException.unauthorized();
        }
    }

    private static Set<String> rolesOf(Jwt jwt) {
        Object realmAccess = jwt.getClaims().get("realm_access");
        Set<String> roles = new HashSet<>();
        if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> list) {
            list.forEach(role -> roles.add(String.valueOf(role)));
        }
        return roles;
    }

    private static void authorise(Route route, Caller caller) {
        boolean allowed =
                switch (route.access()) {
                    case PUBLIC -> true;
                    case READ -> caller.canRead();
                    case WRITE -> caller.canWrite();
                    case KEY -> caller.keyName() != null && route.keys().contains(caller.keyName());
                };
        if (!allowed) {
            throw ApiException.forbidden("Access denied");
        }
    }

    private static ApiException methodNotAllowed(List<Route> onPath) {
        Set<String> methods = new LinkedHashSet<>();
        onPath.forEach(r -> methods.add(r.method()));
        return new ApiException(
                ProblemType.METHOD_NOT_ALLOWED,
                "Method not allowed on this path",
                List.of(),
                Map.of(HttpHeaders.ALLOW, String.join(", ", methods)));
    }

    private static void checkAccept(HttpServletRequest request, Route route) {
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        if (accept == null || accept.isBlank()) {
            return;
        }
        try {
            for (MediaType wanted : MediaType.parseMediaTypes(accept)) {
                if (wanted.getQualityValue() > 0 && route.produces().stream().anyMatch(wanted::isCompatibleWith)) {
                    return;
                }
            }
        } catch (InvalidMediaTypeException e) {
            throw new ApiException(ProblemType.NOT_ACCEPTABLE, "The Accept header is not valid");
        }
        throw new ApiException(ProblemType.NOT_ACCEPTABLE, "Media type not acceptable; use " + route.produces());
    }

    private static void checkContentType(HttpServletRequest request, Route route) {
        if (route.body() == BodyKind.NONE) {
            return;
        }
        String contentType = request.getContentType();
        boolean hasBody = request.getContentLengthLong() > 0 || request.getHeader("Transfer-Encoding") != null;
        if (contentType == null) {
            if (hasBody) {
                throw new ApiException(ProblemType.UNSUPPORTED_MEDIA_TYPE, "Content-Type header is required");
            }
            return;
        }
        MediaType expected =
                route.body() == BodyKind.MULTIPART ? MediaType.MULTIPART_FORM_DATA : MediaType.APPLICATION_JSON;
        try {
            MediaType given = MediaType.parseMediaType(contentType);
            if (given.getType().equalsIgnoreCase(expected.getType())
                    && given.getSubtype().equalsIgnoreCase(expected.getSubtype())) {
                return;
            }
        } catch (InvalidMediaTypeException e) {
            // falls through to 415
        }
        throw new ApiException(ProblemType.UNSUPPORTED_MEDIA_TYPE, "Content-Type must be " + expected);
    }

    private static void checkSize(HttpServletRequest request, Route route) {
        if (request.getContentLengthLong() > route.maxBody()) {
            throw new ApiException(
                    ProblemType.PAYLOAD_TOO_LARGE, "Request body larger than " + route.maxBody() + " bytes");
        }
    }

    private static void checkQuery(HttpServletRequest request, Route route) {
        String query = request.getQueryString();
        if (query == null || query.isEmpty()) {
            return;
        }
        Set<String> seen = new HashSet<>();
        for (String pair : query.split("&")) {
            String rawName = pair.contains("=") ? pair.substring(0, pair.indexOf('=')) : pair;
            String name;
            try {
                name = URLDecoder.decode(rawName, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                throw ApiException.badRequest("query", "Query string cannot be read");
            }
            if (pair.isEmpty()) {
                continue;
            }
            if (name.isEmpty()) {
                throw ApiException.badRequest("query", "Query parameter without a name");
            }
            if (!route.query().contains(name)) {
                throw ApiException.badRequest(name, "Unknown query parameter");
            }
            if (!seen.add(name)) {
                throw ApiException.badRequest(name, "Query parameter given more than once");
            }
        }
        try {
            request.getParameterMap();
        } catch (RuntimeException e) {
            throw ApiException.badRequest("query", "Query string cannot be read");
        }
    }

    /** Request whose body stream fails with 413 beyond the limit, also without Content-Length. */
    static final class LimitedRequest extends HttpServletRequestWrapper {
        private final long limit;
        private ServletInputStream stream;

        LimitedRequest(HttpServletRequest request, long limit) {
            super(request);
            this.limit = limit;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            if (stream == null) {
                stream = new LimitedInputStream(super.getInputStream(), limit);
            }
            return stream;
        }

        @Override
        public BufferedReader getReader() throws IOException {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
