package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Checks what does not depend on the content, after the security checks and before any work: path 404, method 405, size
 * 413, media type 415, Accept 406 (D23, D42).
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
class RequestCheckFilter extends OncePerRequestFilter {

    /** The largest request body: 1 MB (D27). */
    static final int MAX_BODY_BYTES = 1024 * 1024;

    private final ProblemWriter problems;

    RequestCheckFilter(ProblemWriter problems) {
        this.problems = problems;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return ContractRoute.PATH.equals(request.getRequestURI()) && "GET".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<ProblemType> refusal = check(request, response);
        if (refusal.isPresent()) {
            problems.write(response, refusal.get());
        } else {
            chain.doFilter(request, response);
        }
    }

    private Optional<ProblemType> check(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<ApiOperation> atPath = ApiOperation.at(request.getRequestURI());
        Optional<ApiOperation> operation = ApiOperation.of(request.getMethod(), request.getRequestURI());
        if (operation.isEmpty()) {
            return Optional.of(unknown(request, response, atPath));
        }
        if (request.getRequestURI().indexOf(';') >= 0) {
            return Optional.of(ProblemType.BAD_REQUEST);
        }
        MediaType expected = operation.get().body();
        if (expected != null) {
            if (request.getContentLengthLong() > MAX_BODY_BYTES) {
                return Optional.of(ProblemType.PAYLOAD_TOO_LARGE);
            }
            byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
            if (body.length > MAX_BODY_BYTES) {
                return Optional.of(ProblemType.PAYLOAD_TOO_LARGE);
            }
            if (!isMediaType(request.getContentType(), expected, body.length == 0)) {
                return Optional.of(ProblemType.UNSUPPORTED_MEDIA_TYPE);
            }
            RequestFacts.body(request, body);
        }
        return acceptsJson(request) ? Optional.empty() : Optional.of(ProblemType.NOT_ACCEPTABLE);
    }

    private static ProblemType unknown(
            HttpServletRequest request, HttpServletResponse response, List<ApiOperation> atPath) {
        boolean isContract = ContractRoute.PATH.equals(request.getRequestURI());
        if (atPath.isEmpty() && !isContract) {
            return ProblemType.NOT_FOUND;
        }
        String allowed = isContract
                ? "GET"
                : atPath.stream().map(o -> o.method().name()).distinct().collect(Collectors.joining(", "));
        response.setHeader(HttpHeaders.ALLOW, allowed);
        return ProblemType.METHOD_NOT_ALLOWED;
    }

    /** An empty body without a media type goes on to validation, which names the missing fields. */
    private static boolean isMediaType(String contentType, MediaType expected, boolean emptyBody) {
        if (contentType == null) {
            return emptyBody;
        }
        try {
            return MediaType.parseMediaType(contentType).equalsTypeAndSubtype(expected);
        } catch (InvalidMediaTypeException _) {
            return false;
        }
    }

    private static boolean acceptsJson(HttpServletRequest request) {
        String accept = String.join(",", Collections.list(request.getHeaders(HttpHeaders.ACCEPT)));
        if (accept.isBlank()) {
            return true;
        }
        try {
            return MediaType.parseMediaTypes(accept).stream()
                    .anyMatch(type -> type.getQualityValue() > 0 && type.includes(MediaType.APPLICATION_JSON));
        } catch (InvalidMediaTypeException _) {
            return false;
        }
    }
}
