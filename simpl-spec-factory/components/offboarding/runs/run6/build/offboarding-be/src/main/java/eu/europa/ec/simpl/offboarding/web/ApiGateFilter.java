package eu.europa.ec.simpl.offboarding.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * After the token and role checks: path exists (404), method declared (405 with Allow), Accept (406), Content-Type of
 * a body (415), size (413), then path parameters, query and body (400). Order of D153, D120, D142, D143.
 */
public class ApiGateFilter extends OncePerRequestFilter {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();
    private static final Pattern UUID_RE =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final MediaType PROBLEM = MediaType.valueOf("application/problem+json");
    private static final List<String> STATES = List.of("PENDING", "CONFIRMED", "CANCELLED", "EXPIRED");
    private final ProblemWriter writer;
    private final int maxBody;
    private final int managementPort;

    public ApiGateFilter(ProblemWriter writer, int maxBody, int managementPort) {
        this.writer = writer;
        this.maxBody = maxBody;
        this.managementPort = managementPort;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getLocalPort() == managementPort;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        try {
            HttpServletRequest next = gate(req);
            chain.doFilter(next, res);
        } catch (ApiException e) {
            writer.write(req, res, e.type(), e.getMessage(), e.allow());
        }
    }

    HttpServletRequest gate(HttpServletRequest req) throws IOException {
        String method = req.getMethod();
        Routes.Match m = Routes.match(req.getRequestURI());
        if (m == null) {
            throw new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The resource does not exist");
        }
        if (!m.route().methods().contains(method)) {
            throw new ApiException(
                    ProblemType.METHOD_NOT_ALLOWED,
                    "The method is not allowed on this path",
                    m.route().allow());
        }
        checkAccept(req);
        String body = null;
        if (Routes.hasBody(m, method)) {
            body = readBody(req);
        }
        if (Boolean.TRUE.equals(req.getAttribute(RequestContext.BAD_QUERY))) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The query string cannot be parsed");
        }
        if (!Routes.isOpenApi(m)) {
            requireUuid(m.participantId(), "participantId");
            if (m.secondId() != null) {
                requireUuid(m.secondId(), m.route() == Routes.OFFBOARDING ? "offboardingId" : "requestId");
            }
        }
        if (m.route() == Routes.FORCED && "GET".equals(method)) {
            validateStates(req.getQueryString());
        }
        if (body != null || Routes.hasBody(m, method)) {
            req.setAttribute(RequestContext.REASON, validateReason(body));
        }
        return new AcceptOverride(req, !Routes.hasBody(m, method));
    }

    private static void checkAccept(HttpServletRequest req) {
        Enumeration<String> values = req.getHeaders("Accept");
        if (values == null || !values.hasMoreElements()) {
            return;
        }
        String joined = String.join(",", Collections.list(values));
        if (joined.isBlank()) {
            return;
        }
        List<MediaType> types;
        try {
            types = MediaType.parseMediaTypes(joined);
        } catch (IllegalArgumentException e) {
            throw new ApiException(ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
        }
        for (MediaType t : types) {
            if (t.getQualityValue() > 0 && (t.includes(MediaType.APPLICATION_JSON) || t.includes(PROBLEM))) {
                return;
            }
        }
        throw new ApiException(ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
    }

    private String readBody(HttpServletRequest req) throws IOException {
        long length = req.getContentLengthLong();
        String chunked = req.getHeader("Transfer-Encoding");
        boolean hasBody = length > 0 || (length < 0 && chunked != null);
        String contentType = req.getContentType();
        if (hasBody && !isJson(contentType)) {
            throw new ApiException(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
        }
        if (length > maxBody) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
        }
        if (!hasBody) {
            return null;
        }
        byte[] bytes;
        try (InputStream in = req.getInputStream()) {
            bytes = in.readNBytes(maxBody + 1);
        }
        if (bytes.length > maxBody) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
        }
        if (bytes.length == 0) {
            return null;
        }
        try {
            return StandardCharsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The request body is not valid UTF-8");
        }
    }

    static boolean isJson(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return false;
        }
        try {
            MediaType t = MediaType.parseMediaType(contentType);
            if (!MediaType.APPLICATION_JSON.equalsTypeAndSubtype(t)) {
                return false;
            }
            String charset = t.getParameter("charset");
            return charset == null || charset.replace("\"", "").equalsIgnoreCase("utf-8");
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    static String validateReason(String body) {
        if (body == null || body.isBlank()) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The body must hold a reason");
        }
        JsonNode node;
        try {
            node = JSON.readTree(body);
        } catch (JacksonException e) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The body is not valid JSON");
        }
        if (node == null || !node.isObject()) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The body must be a JSON object with a reason");
        }
        for (String name : node.propertyNames()) {
            if (!"reason".equals(name)) {
                throw new ApiException(ProblemType.INVALID_INPUT, "Unknown member '" + safe(name) + "'");
            }
        }
        JsonNode reason = node.get("reason");
        if (reason == null || reason.isNull()) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The reason is missing");
        }
        if (!reason.isString()) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The reason must be a string");
        }
        String text = reason.asString();
        int len = text.codePointCount(0, text.length());
        if (len < 20 || len > 2000) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The reason must have 20 to 2000 characters");
        }
        if (text.strip().isEmpty() || !Pattern.compile("\\S").matcher(text).find()) {
            throw new ApiException(ProblemType.INVALID_INPUT, "The reason must not be only spaces");
        }
        return text;
    }

    private static String safe(String s) {
        String c = s.replaceAll("\\p{Cntrl}", "");
        return c.length() > 50 ? c.substring(0, 50) : c;
    }

    static void requireUuid(String value, String name) {
        if (value == null || !UUID_RE.matcher(value).matches()) {
            throw new ApiException(ProblemType.INVALID_INPUT, "Path parameter '" + name + "' must be a UUID");
        }
        UUID.fromString(value);
    }

    static void validateStates(String query) {
        if (query == null || query.isEmpty()) {
            return;
        }
        for (String pair : query.split("&", -1)) {
            int eq = pair.indexOf('=');
            String name = QueryCheck.decode(eq < 0 ? pair : pair.substring(0, eq));
            if (!"states".equals(name)) {
                continue;
            }
            String value = eq < 0 ? "" : QueryCheck.decode(pair.substring(eq + 1));
            for (String v : value.split(",", -1)) {
                if (!STATES.contains(v)) {
                    throw new ApiException(
                            ProblemType.INVALID_INPUT, "Query parameter 'states' has a value that is not allowed");
                }
            }
        }
    }

    /**
     * Lets every acceptable Accept header reach Spring MVC as one it can serve (the answer types are fixed). On
     * operations without a request body the body is ignored, so its Content-Type is hidden too.
     */
    static final class AcceptOverride extends HttpServletRequestWrapper {
        private static final String VALUE = "application/json, application/problem+json";
        private final boolean hideContentType;

        AcceptOverride(HttpServletRequest request, boolean hideContentType) {
            super(request);
            this.hideContentType = hideContentType;
        }

        private boolean hidden(String name) {
            return hideContentType && "Content-Type".equalsIgnoreCase(name);
        }

        @Override
        public String getContentType() {
            return hideContentType ? null : super.getContentType();
        }

        @Override
        public String getHeader(String name) {
            if (hidden(name)) {
                return null;
            }
            return "Accept".equalsIgnoreCase(name) ? VALUE : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (hidden(name)) {
                return Collections.emptyEnumeration();
            }
            return "Accept".equalsIgnoreCase(name) ? Collections.enumeration(List.of(VALUE)) : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            if (!hideContentType) {
                return super.getHeaderNames();
            }
            List<String> names = Collections.list(super.getHeaderNames());
            names.removeIf(n -> "Content-Type".equalsIgnoreCase(n));
            return Collections.enumeration(names);
        }
    }
}
