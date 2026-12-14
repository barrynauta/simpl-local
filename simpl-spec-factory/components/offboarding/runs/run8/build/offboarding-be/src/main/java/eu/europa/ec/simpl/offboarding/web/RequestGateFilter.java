package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.domain.ReasonRule;
import eu.europa.ec.simpl.offboarding.domain.RequestState;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Runs after authentication and authorisation and applies the rest of the refusal order of D120 and D153:
 * 404 unknown path, 405 with Allow, 415, 413, 406, 400 (path, query, body). Puts the operation name, the path ids
 * and the validated reason on the request for the controllers.
 */
public class RequestGateFilter extends OncePerRequestFilter {

    public static final String PATH_IDS = "offboarding.pathIds";
    public static final String REASON = "offboarding.reason";
    public static final String STATES = "offboarding.states";
    public static final String OPENAPI_PATH = "/v1/openapi.yaml";

    private static final Pattern UUID_PATTERN =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final List<MediaType> PRODUCED =
            List.of(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON);

    private final ProblemWriter problems;
    private final int maxBody;
    private final int managementPort;
    private final JsonMapper json = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    public RequestGateFilter(ProblemWriter problems, OffboardingProperties properties, int managementPort) {
        this.problems = problems;
        this.maxBody = properties.maxBodyBytes();
        this.managementPort = managementPort;
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return true;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        CorrelationFilter.keepUser(request);
        if (request.getLocalPort() == managementPort) {
            chain.doFilter(request, response);
            return;
        }
        String path = request.getRequestURI();
        String method = request.getMethod();
        if (OPENAPI_PATH.equals(path)) {
            if (!"GET".equals(method)) {
                response.setHeader("Allow", "GET");
                problems.write(request, response, ProblemType.METHOD_NOT_ALLOWED, "Allowed: GET.");
                return;
            }
            chain.doFilter(request, response);
            return;
        }
        Optional<Route.Match> found = Route.match(path);
        if (found.isEmpty()) {
            problems.write(request, response, ProblemType.RESOURCE_NOT_FOUND, "There is no resource at this path.");
            return;
        }
        Route.Match match = found.get();
        String operation = match.route().operations().get(method);
        if (operation == null) {
            response.setHeader("Allow", match.allow());
            problems.write(request, response, ProblemType.METHOD_NOT_ALLOWED, "Allowed: " + match.allow() + ".");
            return;
        }
        request.setAttribute(ProblemWriter.OPERATION, operation);

        boolean bodyExpected = match.route().bodyRequired() && "POST".equals(method);
        boolean bodyAnnounced = request.getContentLengthLong() > 0
                || (request.getContentLengthLong() < 0 && request.getHeader("Transfer-Encoding") != null);
        String contentType = request.getHeader("Content-Type");
        boolean contentTypeReadable = true;
        MediaType mediaType = null;
        if (contentType != null) {
            try {
                mediaType = MediaType.parseMediaType(contentType);
                // A multipart type without its boundary cannot be read (REG-004, D120).
                if ("multipart".equalsIgnoreCase(mediaType.getType()) && mediaType.getParameter("boundary") == null) {
                    contentTypeReadable = false;
                }
            } catch (InvalidMediaTypeException e) {
                contentTypeReadable = false;
            }
        }
        if (bodyAnnounced && !isJson(mediaType)) {
            problems.write(request, response, ProblemType.UNSUPPORTED_MEDIA_TYPE, "The body must be application/json.");
            return;
        }
        if (request.getContentLengthLong() > maxBody) {
            problems.write(
                    request, response, ProblemType.PAYLOAD_TOO_LARGE, "The body is larger than " + maxBody + " bytes.");
            return;
        }
        byte[] body = bodyAnnounced ? readBounded(request.getInputStream()) : new byte[0];
        if (body == null) {
            problems.write(
                    request, response, ProblemType.PAYLOAD_TOO_LARGE, "The body is larger than " + maxBody + " bytes.");
            return;
        }
        if (!acceptable(request.getHeaders("Accept"))) {
            problems.write(
                    request,
                    response,
                    ProblemType.NOT_ACCEPTABLE,
                    "The answer is application/json or application/problem+json.");
            return;
        }
        Map<String, String[]> parameters = parseQuery(request.getQueryString());
        String invalid = validatePath(match);
        if (invalid == null && parameters == null) {
            invalid = "The query string is malformed.";
        }
        if (invalid == null && "listForcedOffboardingRequests".equals(operation)) {
            invalid = validateStates(request, parameters);
        }
        if (invalid == null && !contentTypeReadable) {
            invalid = "The Content-Type header cannot be read.";
        }
        if (invalid == null && bodyExpected) {
            invalid = validateBody(request, body);
        }
        if (invalid != null) {
            problems.write(request, response, ProblemType.INVALID_INPUT, invalid);
            return;
        }
        request.setAttribute(
                PATH_IDS, match.segments().stream().map(UUID::fromString).toList());
        chain.doFilter(new GatedRequest(request, body, parameters), response);
    }

    static boolean isJson(MediaType type) {
        if (type == null || !MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type)) {
            return false;
        }
        String charset = type.getParameter("charset");
        return charset == null || charset.replace("\"", "").equalsIgnoreCase("utf-8");
    }

    private byte[] readBounded(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int total = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            total += n;
            if (total > maxBody) {
                return null;
            }
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    static boolean acceptable(java.util.Enumeration<String> headers) {
        List<String> values = headers == null ? List.of() : java.util.Collections.list(headers);
        if (values.isEmpty()) {
            return true;
        }
        try {
            List<MediaType> accepted = MediaType.parseMediaTypes(values);
            if (accepted.isEmpty()) {
                return true;
            }
            for (MediaType a : accepted) {
                for (MediaType p : PRODUCED) {
                    if (a.isCompatibleWith(p) && a.getQualityValue() > 0) {
                        return true;
                    }
                }
            }
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    /** Query string parsed strictly; null when it cannot be decoded (D143). */
    static Map<String, String[]> parseQuery(String query) {
        Map<String, List<String>> values = new LinkedHashMap<>();
        if (query != null && !query.isEmpty()) {
            for (String pair : query.split("&", -1)) {
                if (pair.isEmpty()) {
                    continue;
                }
                int eq = pair.indexOf('=');
                String name;
                String value;
                try {
                    name = URLDecoder.decode(eq < 0 ? pair : pair.substring(0, eq), StandardCharsets.UTF_8);
                    if (name.isEmpty()) {
                        return null; // a parameter without a name is malformed (D143)
                    }
                    value = eq < 0 ? "" : URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                } catch (IllegalArgumentException e) {
                    return null;
                }
                values.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
            }
        }
        Map<String, String[]> result = new LinkedHashMap<>();
        values.forEach((k, v) -> result.put(k, v.toArray(String[]::new)));
        return result;
    }

    private static String validatePath(Route.Match match) {
        for (String segment : match.segments()) {
            if (!UUID_PATTERN.matcher(segment).matches()) {
                return "A path id is not a UUID: " + segment.substring(0, Math.min(segment.length(), 64)) + ".";
            }
        }
        return null;
    }

    private static String validateStates(HttpServletRequest request, Map<String, String[]> parameters) {
        Set<RequestState> states = new java.util.LinkedHashSet<>();
        for (String raw : GatedRequest.values(parameters, "states")) {
            for (String value : raw.split(",", -1)) {
                try {
                    if (!states.add(RequestState.valueOf(value))) {
                        return "The query parameter states repeats a value.";
                    }
                } catch (IllegalArgumentException e) {
                    return "The query parameter states has an unknown value.";
                }
            }
        }
        request.setAttribute(STATES, states);
        return null;
    }

    private String validateBody(HttpServletRequest request, byte[] body) {
        if (body.length == 0) {
            return "A JSON body with a reason is required.";
        }
        JsonNode node;
        try {
            node = json.readTree(new String(body, StandardCharsets.UTF_8));
        } catch (RuntimeException e) {
            return "The body is not valid JSON.";
        }
        if (node == null || !node.isObject()) {
            return "The body must be a JSON object.";
        }
        for (String name : node.propertyNames()) {
            if (!"reason".equals(name)) {
                return "Unknown member: " + name.substring(0, Math.min(name.length(), 64)) + ".";
            }
        }
        JsonNode reason = node.get("reason");
        if (reason == null || reason.isNull()) {
            return "The member reason is required.";
        }
        if (!reason.isString()) {
            return "The member reason must be a string.";
        }
        String violation = ReasonRule.violation(reason.asString());
        if (violation != null) {
            return violation;
        }
        request.setAttribute(REASON, reason.asString());
        return null;
    }
}
