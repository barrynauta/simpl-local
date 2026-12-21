package eu.simpl.contract.common.security;

import eu.simpl.contract.common.web.FieldError;
import eu.simpl.contract.common.web.Messages;
import eu.simpl.contract.common.web.ProblemType;
import eu.simpl.contract.common.web.ProblemWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Applies the order of checks of D60 and D63 before any controller runs: 401 credentials, 404 unknown path, 405
 * undeclared method (D63), 403 role or key scope, 406 Accept, 415 Content-Type, 413 size, 400 unknown query
 * parameters. Validation of path values and bodies, 404 for objects and 409 follow in the controllers.
 */
public class GateFilter extends OncePerRequestFilter {
    private final RouteTable routes;
    private final ApiKeys keys;
    private final TokenVerifier tokens;
    private final ProblemWriter problems;

    public GateFilter(RouteTable routes, ApiKeys keys, TokenVerifier tokens, ProblemWriter problems) {
        this.routes = routes;
        this.keys = keys;
        this.tokens = tokens;
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest rq, HttpServletResponse rs, FilterChain chain)
            throws ServletException, IOException {
        String path = rq.getRequestURI();
        List<Route> onPath = routes.onPath(path);
        Route route = RouteTable.forMethod(onPath, rq.getMethod());
        if (route != null) {
            rq.setAttribute(ProblemWriter.ATTR_OPERATION, route.operationId());
            rq.setAttribute(ProblemWriter.ATTR_IDS, RouteTable.variables(route, path));
            if (route.auth() == Auth.PUBLIC) {
                rq.setAttribute(Caller.ATTR, new Caller(Auth.PUBLIC, null, null, Set.of()));
                checkAndContinue(route, rq, rs, chain);
                return;
            }
        }
        Credentials cred = credentials(rq);
        if (onPath.isEmpty() || route == null) {
            if (!cred.anyValid()) {
                fail(rq, rs, ProblemType.UNAUTHORIZED, Messages.UNAUTHORIZED);
            } else if (onPath.isEmpty()) {
                fail(rq, rs, ProblemType.NOT_FOUND, Messages.NO_PATH);
            } else {
                rs.setHeader("Allow", String.join(", ", RouteTable.allow(onPath)));
                fail(rq, rs, ProblemType.METHOD_NOT_ALLOWED, Messages.METHOD);
            }
            return;
        }
        ProblemType denied = authorise(route, cred);
        if (denied == ProblemType.UNAUTHORIZED) {
            fail(rq, rs, denied, Messages.UNAUTHORIZED);
            return;
        }
        if (denied == ProblemType.FORBIDDEN) {
            // D28: 406, 415, 413 and query validation come before 403.
            forbidAfterChecks(route, rq, rs);
            return;
        }
        rq.setAttribute(Caller.ATTR, route.auth() == Auth.API_KEY ? cred.keyCaller() : cred.user());
        checkAndContinue(route, rq, rs, chain);
    }

    private void checkAndContinue(Route route, HttpServletRequest rq, HttpServletResponse rs, FilterChain chain)
            throws IOException, ServletException {
        boolean hasBody = rq.getContentLengthLong() > 0 || rq.getHeader("Transfer-Encoding") != null;
        if (headersRejected(route, rq, rs, hasBody)) {
            return;
        }
        List<FieldError> unknown = unknownQuery(route, rq.getQueryString());
        if (!unknown.isEmpty()) {
            problems.write(rq, rs, ProblemType.BAD_REQUEST, Messages.VALIDATION, unknown);
            return;
        }
        HttpServletRequest next = route.hasBody() && hasBody ? new LimitedBodyRequest(rq, route.maxBody()) : rq;
        chain.doFilter(next, rs);
    }

    private void forbidAfterChecks(Route route, HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        boolean hasBody = rq.getContentLengthLong() > 0 || rq.getHeader("Transfer-Encoding") != null;
        if (headersRejected(route, rq, rs, hasBody)) {
            return;
        }
        List<FieldError> unknown = unknownQuery(route, rq.getQueryString());
        if (!unknown.isEmpty()) {
            problems.write(rq, rs, ProblemType.BAD_REQUEST, Messages.VALIDATION, unknown);
            return;
        }
        fail(rq, rs, ProblemType.FORBIDDEN, Messages.FORBIDDEN);
    }

    /** The 406, 415 and 413 checks, in that order: true when one failed and the problem was written. */
    private boolean headersRejected(Route route, HttpServletRequest rq, HttpServletResponse rs, boolean hasBody)
            throws IOException {
        if (!acceptable(route, rq.getHeader("Accept"))) {
            fail(rq, rs, ProblemType.NOT_ACCEPTABLE, Messages.NOT_ACCEPTABLE);
            return true;
        }
        if (route.hasBody() && (hasBody || route.bodyRequired()) && !supported(route, rq.getContentType())) {
            fail(rq, rs, ProblemType.UNSUPPORTED_MEDIA_TYPE, Messages.MEDIA_TYPE);
            return true;
        }
        if (route.hasBody() && rq.getContentLengthLong() > route.maxBody()) {
            fail(rq, rs, ProblemType.PAYLOAD_TOO_LARGE, Messages.TOO_LARGE);
            return true;
        }
        return false;
    }

    private static List<FieldError> unknownQuery(Route route, String query) {
        List<FieldError> unknown = new ArrayList<>();
        for (String name : queryNames(query)) {
            if (!route.query().contains(name)) {
                unknown.add(new FieldError(name, "Unknown query parameter."));
            }
        }
        return unknown;
    }

    static Set<String> queryNames(String query) {
        Set<String> names = new java.util.LinkedHashSet<>();
        if (query == null || query.isEmpty()) {
            return names;
        }
        for (String part : query.split("&")) {
            if (part.isEmpty()) {
                continue;
            }
            String key = part.contains("=") ? part.substring(0, part.indexOf('=')) : part;
            try {
                names.add(java.net.URLDecoder.decode(key, java.nio.charset.StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                names.add(key);
            }
        }
        return names;
    }

    private ProblemType authorise(Route route, Credentials cred) {
        if (route.auth() == Auth.API_KEY) {
            if (cred.keyPresent()) {
                if (cred.keyName() == null) {
                    return ProblemType.UNAUTHORIZED;
                }
                return route.allowed().contains(cred.keyName()) ? null : ProblemType.FORBIDDEN;
            }
            // D26: a bearer token is no API key; the operation's credential is missing (401).
            return ProblemType.UNAUTHORIZED;
        }
        if (cred.bearerPresent()) {
            if (cred.user() == null) {
                return ProblemType.UNAUTHORIZED;
            }
            boolean hasRole = cred.user().roles().stream().anyMatch(route.allowed()::contains);
            return hasRole ? null : ProblemType.FORBIDDEN;
        }
        // D26: an API key is no user token; the operation's credential is missing (401).
        return ProblemType.UNAUTHORIZED;
    }

    static boolean acceptable(Route route, String accept) {
        if (accept == null || accept.isBlank()) {
            return true;
        }
        List<MediaType> wanted;
        try {
            wanted = MediaType.parseMediaTypes(accept);
        } catch (InvalidMediaTypeException e) {
            return false;
        }
        for (MediaType w : wanted) {
            if (accepts(route, w)) {
                return true;
            }
        }
        return false;
    }

    private static boolean accepts(Route route, MediaType w) {
        if (w.isWildcardType() || w.getQualityValue() == 0) {
            return w.isWildcardType() && w.getQualityValue() > 0;
        }
        if (w.isCompatibleWith(MediaType.APPLICATION_JSON) && !w.isWildcardSubtype()) {
            return true;
        }
        for (String p : route.produces()) {
            if (w.isCompatibleWith(MediaType.parseMediaType(p))) {
                return true;
            }
        }
        return false;
    }

    static boolean supported(Route route, String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return false;
        }
        try {
            MediaType given = MediaType.parseMediaType(contentType);
            for (String c : route.consumes()) {
                MediaType m = MediaType.parseMediaType(c);
                if (m.getType().equals(given.getType()) && m.getSubtype().equals(given.getSubtype())) {
                    return true;
                }
            }
        } catch (InvalidMediaTypeException e) {
            return false;
        }
        return false;
    }

    private void fail(HttpServletRequest rq, HttpServletResponse rs, ProblemType type, String detail)
            throws IOException {
        problems.write(rq, rs, type, detail, List.of());
    }

    private Credentials credentials(HttpServletRequest rq) {
        String key = rq.getHeader("X-Api-Key");
        String auth = rq.getHeader("Authorization");
        boolean bearer = auth != null && !auth.isBlank();
        Caller user = null;
        if (bearer && auth.regionMatches(true, 0, "Bearer ", 0, 7) && auth.length() > 7) {
            user = tokens.verify(auth.substring(7).trim());
        }
        boolean keyPresent = key != null && !key.isEmpty();
        return new Credentials(keyPresent, keyPresent ? keys.nameOf(key) : null, bearer, user);
    }

    record Credentials(boolean keyPresent, String keyName, boolean bearerPresent, Caller user) {
        boolean anyValid() {
            return keyName != null || user != null;
        }

        Caller keyCaller() {
            return new Caller(Auth.API_KEY, keyName, null, Set.of());
        }
    }

    /** Lets tests and routes see the declared variables of a path. */
    public static Map<String, String> pathVariables(HttpServletRequest rq) {
        Object ids = rq.getAttribute(ProblemWriter.ATTR_IDS);
        if (ids instanceof Map<?, ?> m) {
            @SuppressWarnings("unchecked")
            Map<String, String> vars = (Map<String, String>) m;
            return vars;
        }
        return Map.of();
    }
}
