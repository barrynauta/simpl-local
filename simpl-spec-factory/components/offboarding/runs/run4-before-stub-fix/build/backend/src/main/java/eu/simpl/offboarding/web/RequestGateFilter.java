package eu.simpl.offboarding.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Runs after the token and role checks and applies the rest of the D5 order before a controller sees the call:
 * unknown path 404, undeclared method 405 with Allow (D142, A31), 415 before 413 and 400 for a missing body
 * (D120), Accept 406, malformed query strings and wrong parameter values 400 (D143), path ids that are not
 * UUIDs 400. The body is read here (at most the limit) and handed on.
 */
public class RequestGateFilter extends OncePerRequestFilter {

    public static final String ATTR_OPERATION = "offboarding.operation";
    public static final String ATTR_BODY = "offboarding.body";
    private static final MediaType PROBLEM = MediaType.parseMediaType(Problems.MEDIA_TYPE);

    private final int maxBodyBytes;

    public RequestGateFilter(int maxBodyBytes) {
        this.maxBodyBytes = maxBodyBytes;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/v1/") && !request.getRequestURI().equals("/v1");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<Routes.Match> match = Routes.match(request.getRequestURI());
        if (match.isEmpty()) {
            Problems.write(request, response, ProblemType.RESOURCE_NOT_FOUND, "No resource at this path");
            return;
        }
        Routes.Route route = match.get().route();
        Routes.Operation operation = route.operation(request.getMethod());
        if (operation == null) {
            response.setHeader("Allow", route.allow());
            Problems.write(request, response, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path");
            return;
        }
        request.setAttribute(ATTR_OPERATION, operation.id());
        if (operation.static_()) {
            chain.doFilter(request, response);
            return;
        }
        String bodyProblem = null;
        if (operation.hasBody()) {
            BodyRead body = readBody(request);
            if (body.problem() != null) {
                Problems.write(request, response, body.problem(), body.detail());
                return;
            }
            bodyProblem = body.bytes() == null || body.bytes().length == 0 ? "The request body with member 'reason' is required" : null;
            request.setAttribute(ATTR_BODY, body.bytes());
        }
        if (!acceptable(request.getHeader("Accept"))) {
            Problems.write(request, response, ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
            return;
        }
        String inputProblem = QueryStrings.problem(request.getQueryString(), operation.id());
        if (inputProblem == null) {
            inputProblem = match.get().uuidProblem();
        }
        if (inputProblem == null) {
            inputProblem = bodyProblem;
        }
        if (inputProblem != null) {
            Problems.write(request, response, ProblemType.INVALID_INPUT, inputProblem);
            return;
        }
        chain.doFilter(request, response);
    }

    private record BodyRead(byte[] bytes, ProblemType problem, String detail) {
    }

    private BodyRead readBody(HttpServletRequest request) throws IOException {
        long length = request.getContentLengthLong();
        boolean chunked = "chunked".equalsIgnoreCase(request.getHeader("Transfer-Encoding"));
        if (length <= 0 && !chunked) {
            return new BodyRead(null, null, null);
        }
        if (!isJson(request.getContentType())) {
            return new BodyRead(null, ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
        }
        if (length > maxBodyBytes) {
            return new BodyRead(null, ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
        }
        byte[] bytes;
        try (InputStream in = request.getInputStream()) {
            bytes = in.readNBytes(maxBodyBytes + 1);
        }
        if (bytes.length > maxBodyBytes) {
            return new BodyRead(null, ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
        }
        return new BodyRead(bytes, null, null);
    }

    static boolean isJson(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return false;
        }
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            return "application".equalsIgnoreCase(type.getType()) && "json".equalsIgnoreCase(type.getSubtype());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    static boolean acceptable(String accept) {
        if (accept == null || accept.isBlank()) {
            return true;
        }
        try {
            List<MediaType> types = MediaType.parseMediaTypes(accept);
            for (MediaType type : types) {
                if (type.getQualityValue() > 0
                        && (type.includes(MediaType.APPLICATION_JSON) || type.includes(PROBLEM))) {
                    return true;
                }
            }
            return false;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
