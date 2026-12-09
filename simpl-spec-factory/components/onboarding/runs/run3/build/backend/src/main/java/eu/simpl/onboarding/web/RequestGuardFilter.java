package eu.simpl.onboarding.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Checks of D5 steps 3 to 5, after authentication and the role check: 413 body above the limit (Q3), 415 an
 * operation with a body called without Content-Type application/json, 406 an Accept header that allows neither
 * application/json nor application/problem+json. The body is read here once, bounded, so a body without a
 * Content-Length cannot exceed the limit either.
 */
public class RequestGuardFilter extends OncePerRequestFilter {

    private static final MediaType PROBLEM = MediaType.parseMediaType(ProblemWriter.PROBLEM_JSON);
    private final long maxBodyBytes;

    public RequestGuardFilter(long maxBodyBytes) {
        this.maxBodyBytes = maxBodyBytes;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getAttribute(Route.ATTRIBUTE) == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Route route = (Route) request.getAttribute(Route.ATTRIBUTE);
        if (request.getContentLengthLong() > maxBodyBytes) {
            ProblemWriter.write(response, ProblemType.PAYLOAD_TOO_LARGE, "The request body exceeds the limit");
            return;
        }
        byte[] body = readBounded(request.getInputStream());
        if (body == null) {
            ProblemWriter.write(response, ProblemType.PAYLOAD_TOO_LARGE, "The request body exceeds the limit");
            return;
        }
        if (route.hasBody() && !isJson(request.getContentType())) {
            ProblemWriter.write(
                    response,
                    ProblemType.UNSUPPORTED_MEDIA_TYPE,
                    "The request body must have Content-Type application/json");
            return;
        }
        if (!acceptable(request)) {
            ProblemWriter.write(
                    response,
                    ProblemType.NOT_ACCEPTABLE,
                    "The response is available as application/json or application/problem+json only");
            return;
        }
        chain.doFilter(new GuardedRequest(request, body, route.hasBody()), response);
    }

    private byte[] readBounded(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[64 * 1024];
        long total = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            total += read;
            if (total > maxBodyBytes) {
                return null;
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    static boolean isJson(String contentType) {
        if (contentType == null) {
            return false;
        }
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            return type.getType().equals("application") && type.getSubtype().equalsIgnoreCase("json");
        } catch (InvalidMediaTypeException e) {
            return false;
        }
    }

    static boolean acceptable(HttpServletRequest request) {
        Enumeration<String> headers = request.getHeaders("Accept");
        if (headers == null || !headers.hasMoreElements()) {
            return true;
        }
        StringBuilder joined = new StringBuilder();
        Collections.list(headers)
                .forEach(h -> joined.append(joined.isEmpty() ? "" : ",").append(h));
        if (joined.toString().isBlank()) {
            return true;
        }
        try {
            return MediaType.parseMediaTypes(joined.toString()).stream()
                    .filter(m -> m.getQualityValue() > 0)
                    .anyMatch(m -> m.includes(MediaType.APPLICATION_JSON) || m.includes(PROBLEM));
        } catch (InvalidMediaTypeException e) {
            return false;
        }
    }

    /**
     * The request with its body buffered and the Accept header normalised, so content negotiation never fails. Query
     * parameters are parsed here from the query string only, leniently (an empty name is skipped), and a body is
     * never parsed as a form or multipart: on an operation without a body the Content-Type header is hidden, so a
     * malformed one cannot fail the request.
     */
    static final class GuardedRequest extends HttpServletRequestWrapper {

        private final byte[] body;
        private final boolean hasBody;
        private final Map<String, String[]> parameters;

        GuardedRequest(HttpServletRequest request, byte[] body, boolean hasBody) {
            super(request);
            this.body = body;
            this.hasBody = hasBody;
            this.parameters = parseQuery(request.getQueryString());
        }

        static Map<String, String[]> parseQuery(String query) {
            Map<String, List<String>> values = new LinkedHashMap<>();
            if (query != null) {
                for (String pair : query.split("&")) {
                    int eq = pair.indexOf('=');
                    String name = decode(eq < 0 ? pair : pair.substring(0, eq));
                    String value = eq < 0 ? "" : decode(pair.substring(eq + 1));
                    if (!name.isEmpty()) {
                        values.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
                    }
                }
            }
            Map<String, String[]> result = new LinkedHashMap<>();
            values.forEach((k, v) -> result.put(k, v.toArray(String[]::new)));
            return Collections.unmodifiableMap(result);
        }

        private static String decode(String raw) {
            try {
                return URLDecoder.decode(raw, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                return raw;
            }
        }

        private boolean hidden(String name) {
            String lower = name.toLowerCase(Locale.ROOT);
            return "accept".equals(lower) || (!hasBody && "content-type".equals(lower));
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
        public String getContentType() {
            return hasBody ? super.getContentType() : null;
        }

        @Override
        public String getParameter(String name) {
            String[] v = parameters.get(name);
            return v == null ? null : v[0];
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            return parameters;
        }

        @Override
        public Enumeration<String> getParameterNames() {
            return Collections.enumeration(parameters.keySet());
        }

        @Override
        public String[] getParameterValues(String name) {
            String[] v = parameters.get(name);
            return v == null ? null : v.clone();
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }

        @Override
        public ServletInputStream getInputStream() {
            return new BufferedInputStream(body);
        }
    }

    private static final class BufferedInputStream extends ServletInputStream {

        private final java.io.ByteArrayInputStream in;

        BufferedInputStream(byte[] body) {
            this.in = new java.io.ByteArrayInputStream(body);
        }

        @Override
        public int read() {
            return in.read();
        }

        @Override
        public int read(byte[] b, int off, int len) {
            return in.read(b, off, len);
        }

        @Override
        public boolean isFinished() {
            return in.available() == 0;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setReadListener(ReadListener listener) {
            throw new UnsupportedOperationException("Asynchronous reads are not supported");
        }
    }
}
