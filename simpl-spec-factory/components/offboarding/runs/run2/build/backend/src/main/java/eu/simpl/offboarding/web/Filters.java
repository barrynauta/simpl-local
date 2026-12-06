package eu.simpl.offboarding.web;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.ProblemType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.logstash.logback.marker.Markers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** The filters in front of the controller, in the D5 order. */
public final class Filters {

    private Filters() {
    }

    /** Correlation id and one structured access log line per call (A19, S5, C25, OFFB-11 AC4). */
    public static final class AccessLog extends OncePerRequestFilter {
        private static final Logger LOG = LoggerFactory.getLogger("offboarding.access");

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            String correlationId = UUID.randomUUID().toString();
            long start = System.nanoTime();
            MDC.put(RequestAttributes.CORRELATION_ID, correlationId);
            request.setAttribute(RequestAttributes.CORRELATION_ID, correlationId);
            response.setHeader("X-Correlation-Id", correlationId);
            try {
                chain.doFilter(request, response);
            } finally {
                Map<String, Object> call = new LinkedHashMap<>();
                call.put("correlationId", correlationId);
                call.put("operation", OperationIds.of(request.getMethod(), request.getRequestURI()));
                call.put("method", request.getMethod());
                call.put("path", request.getRequestURI());
                String pid = OperationIds.participantId(request.getRequestURI());
                if (pid != null) {
                    call.put("participantId", pid);
                }
                Object user = request.getAttribute(RequestAttributes.USER_ID);
                if (user != null) {
                    call.put("userId", user);
                }
                call.put("status", response.getStatus());
                Object problem = request.getAttribute(RequestAttributes.PROBLEM_TYPE);
                if (problem != null) {
                    call.put("problemType", problem);
                }
                call.put("durationMs", (System.nanoTime() - start) / 1_000_000);
                if (request.getRequestURI() != null && request.getRequestURI().startsWith("/v1/")) {
                    LOG.info(Markers.append("call", call), "{} {} answered {}", request.getMethod(),
                            request.getRequestURI(), response.getStatus());
                }
                MDC.remove(RequestAttributes.CORRELATION_ID);
            }
        }
    }

    /** 405 methodNotAllowed for a method the path does not declare, before anything else (A31). */
    public static final class MethodGuard extends OncePerRequestFilter {
        private final ProblemWriter problems;

        public MethodGuard(ProblemWriter problems) {
            this.problems = problems;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            OperationIds.Route route = OperationIds.route(request.getRequestURI());
            if (route != null && !route.methods().contains(request.getMethod())) {
                response.setHeader("Allow", String.join(", ", route.methods().stream().sorted().toList()));
                problems.write(request, response, ProblemType.METHOD_NOT_ALLOWED,
                        "The method is not allowed on this path");
                return;
            }
            chain.doFilter(request, response);
        }
    }

    /** After the token and role checks: 413, 415, 406 (D5 order), and the body read once, bounded. */
    public static final class RequestGuard extends OncePerRequestFilter {
        private static final List<MediaType> PRODUCED =
                List.of(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON);

        private final ProblemWriter problems;
        private final OffboardingProperties props;

        public RequestGuard(ProblemWriter problems, OffboardingProperties props) {
            this.problems = problems;
            this.props = props;
        }

        @Override
        protected boolean shouldNotFilter(HttpServletRequest request) {
            return OperationIds.route(request.getRequestURI()) == null
                    || "/v1/openapi.yaml".equals(request.getRequestURI());
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()) {
                request.setAttribute(RequestAttributes.USER_ID, auth.getName());
            }
            boolean post = "POST".equals(request.getMethod());
            if (post && request.getContentLengthLong() > props.maxBodyBytes()) {
                problems.write(request, response, ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
                return;
            }
            byte[] body = post ? readBounded(request.getInputStream(), props.maxBodyBytes()) : new byte[0];
            if (body == null) {
                problems.write(request, response, ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
                return;
            }
            if (post && takesBody(request.getRequestURI()) && !isJson(request.getContentType())) {
                problems.write(request, response, ProblemType.UNSUPPORTED_MEDIA_TYPE,
                        "The request body must be application/json");
                return;
            }
            if (!acceptable(request.getHeaders("Accept"))) {
                problems.write(request, response, ProblemType.NOT_ACCEPTABLE,
                        "The Accept header allows no supported media type");
                return;
            }
            request.setAttribute(RequestAttributes.BODY, new String(body, StandardCharsets.UTF_8));
            chain.doFilter(new CachedBody(request, body), response);
        }

        static boolean takesBody(String path) {
            return path.endsWith("/offboardings") || path.endsWith("/forcedOffboardingRequests");
        }

        static boolean isJson(String contentType) {
            if (contentType == null) {
                return false;
            }
            try {
                MediaType type = MediaType.parseMediaType(contentType);
                return MediaType.APPLICATION_JSON.equalsTypeAndSubtype(type);
            } catch (InvalidMediaTypeException e) {
                return false;
            }
        }

        static boolean acceptable(java.util.Enumeration<String> headers) {
            if (headers == null || !headers.hasMoreElements()) {
                return true;
            }
            StringBuilder all = new StringBuilder();
            while (headers.hasMoreElements()) {
                all.append(all.isEmpty() ? "" : ",").append(headers.nextElement());
            }
            if (all.toString().isBlank()) {
                return true;
            }
            try {
                for (MediaType accepted : MediaType.parseMediaTypes(all.toString())) {
                    if (accepted.getQualityValue() <= 0) {
                        continue;
                    }
                    for (MediaType produced : PRODUCED) {
                        if (accepted.includes(produced)) {
                            return true;
                        }
                    }
                }
                return false;
            } catch (IllegalArgumentException e) {
                return false;
            }
        }

        /** Reads at most max bytes; null when the body is larger. */
        static byte[] readBounded(InputStream in, int max) throws IOException {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int total = 0;
            int n;
            while ((n = in.read(buffer)) != -1) {
                total += n;
                if (total > max) {
                    return null;
                }
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }

    /** A request whose body was already read. */
    static final class CachedBody extends HttpServletRequestWrapper {
        private final byte[] body;

        CachedBody(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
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
                    // synchronous only
                }

                @Override
                public int read() {
                    return in.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
