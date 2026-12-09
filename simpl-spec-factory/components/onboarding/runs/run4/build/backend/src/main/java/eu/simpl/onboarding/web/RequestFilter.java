package eu.simpl.onboarding.web;

import eu.simpl.onboarding.error.GlobalExceptionHandler;
import eu.simpl.onboarding.logging.TraceContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * First filter of every call: trace context (D30), response hardening headers (D26) and the body size bound
 * (a document of 10 MiB is about 14 MiB in base64; anything above 16 MiB is refused with 413).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestFilter extends OncePerRequestFilter {

    static final long MAX_BODY_BYTES = 16L * 1024 * 1024;
    private final JsonMapper mapper;

    public RequestFilter(JsonMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        TraceContext.start(req.getHeader("traceparent"));
        try {
            res.setHeader("X-Content-Type-Options", "nosniff");
            res.setHeader("Cache-Control", "no-store");
            if (req.getContentLengthLong() > MAX_BODY_BYTES) {
                var body = GlobalExceptionHandler.problem(HttpStatus.CONTENT_TOO_LARGE,
                        "The request body is too large", null, req.getRequestURI()).getBody();
                res.setStatus(413);
                res.setContentType("application/problem+json");
                mapper.writeValue(res.getOutputStream(), body);
                return;
            }
            chain.doFilter(req, res);
        } finally {
            TraceContext.clear();
        }
    }
}
