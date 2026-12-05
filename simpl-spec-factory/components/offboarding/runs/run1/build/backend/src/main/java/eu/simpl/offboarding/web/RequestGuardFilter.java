package eu.simpl.offboarding.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The checks between the role and the body of the D5 order: 413 (body over the limit, Q103), 415 (body not sent
 * as application/json) and 406 (Accept allows neither application/json nor application/problem+json).
 * Runs after the security filter chain, so 401 and 403 come first.
 */
@Component
public class RequestGuardFilter extends OncePerRequestFilter {
    private static final MediaType PROBLEM = MediaType.parseMediaType("application/problem+json");

    private final Problems problems;
    private final long maxBytes;

    public RequestGuardFilter(Problems problems, eu.simpl.offboarding.config.OffboardingProperties p) {
        this.problems = problems;
        this.maxBytes = p.maxBodyBytes();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Problems.correlationId(req);
        String op = Problems.operationId(req.getMethod(), req.getRequestURI());
        boolean hasBody = "offboardParticipant".equals(op) || "createForcedOffboardingRequest".equals(op);
        HttpServletRequest effective = req;
        if ("POST".equals(req.getMethod()) || "PUT".equals(req.getMethod()) || "PATCH".equals(req.getMethod())) {
            if (req.getContentLengthLong() > maxBytes) {
                problems.write(req, res, 413, "payloadTooLarge", "The request body is larger than " + maxBytes
                        + " bytes.");
                return;
            }
            byte[] body = readLimited(req.getInputStream());
            if (body.length > maxBytes) {
                problems.write(req, res, 413, "payloadTooLarge", "The request body is larger than " + maxBytes
                        + " bytes.");
                return;
            }
            effective = new CachedBody(req, body);
        }
        if (hasBody && !isJson(req.getContentType())) {
            problems.write(req, res, 415, "unsupportedMediaType", "The body must be sent as application/json.");
            return;
        }
        if (!acceptable(req.getHeader("Accept"))) {
            problems.write(req, res, 406, "notAcceptable",
                    "Accept must allow application/json or application/problem+json.");
            return;
        }
        chain.doFilter(effective, res);
    }

    private byte[] readLimited(InputStream in) throws IOException {
        return in.readNBytes((int) Math.min(Integer.MAX_VALUE - 1, maxBytes + 1));
    }

    static boolean isJson(String contentType) {
        if (contentType == null) {
            return false;
        }
        try {
            MediaType m = MediaType.parseMediaType(contentType);
            return MediaType.APPLICATION_JSON.equalsTypeAndSubtype(m);
        } catch (InvalidMediaTypeException e) {
            return false;
        }
    }

    static boolean acceptable(String accept) {
        if (accept == null || accept.isBlank()) {
            return true;
        }
        try {
            List<MediaType> types = MediaType.parseMediaTypes(accept);
            return types.stream().anyMatch(t -> t.getQualityValue() > 0
                    && (t.includes(MediaType.APPLICATION_JSON) || t.includes(PROBLEM)));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** The request with its body read once, so the limit could be checked. */
    static final class CachedBody extends HttpServletRequestWrapper {
        private final byte[] body;

        CachedBody(HttpServletRequest req, byte[] body) {
            super(req);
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
                public void setReadListener(ReadListener l) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public int read() {
                    return in.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return in.read(b, off, len);
                }
            };
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
