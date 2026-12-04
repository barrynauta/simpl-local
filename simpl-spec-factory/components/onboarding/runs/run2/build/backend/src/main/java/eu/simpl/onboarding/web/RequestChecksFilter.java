package eu.simpl.onboarding.web;

import eu.simpl.onboarding.client.UsersRolesClient;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.service.BusinessLog;
import eu.simpl.onboarding.web.ApiRoutes.Access;
import eu.simpl.onboarding.web.ApiRoutes.Route;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The checks of D5 that come after authentication and the role check, before the body is read:
 * unknown path 404, undeclared method 405 with Allow (D62), not-built operations 404 (D26, D28),
 * pending role request 403 on create (D14), 413 body size (Q3), 415 Content-Type, 406 Accept.
 */
public class RequestChecksFilter extends OncePerRequestFilter {

    private static final MediaType PROBLEM_JSON = MediaType.parseMediaType(ProblemWriter.MEDIA_TYPE);

    private final ProblemWriter problems;
    private final OnboardingProperties props;
    private final UsersRolesClient usersRoles;
    private final BusinessLog log;

    public RequestChecksFilter(ProblemWriter problems, OnboardingProperties props, UsersRolesClient usersRoles,
                               BusinessLog log) {
        this.problems = problems;
        this.props = props;
        this.usersRoles = usersRoles;
        this.log = log;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!ApiRoutes.pathKnown(path)) {
            problems.write(response, ProblemType.RESOURCE_NOT_FOUND, "No resource exists at this path");
            return;
        }
        Optional<Route> found = ApiRoutes.find(request.getMethod(), path);
        if (found.isEmpty()) {
            response.setHeader("Allow", String.join(", ", ApiRoutes.allowed(path)));
            problems.write(response, ProblemType.METHOD_NOT_ALLOWED,
                    "Method " + request.getMethod() + " is not allowed on this path");
            return;
        }
        Route route = found.get();
        if (route.access() == Access.NOT_BUILT) {
            problems.write(response, ProblemType.RESOURCE_NOT_FOUND, "This operation is not available");
            return;
        }
        try {
            // Tomcat refuses malformed query strings (for example a parameter without a name) only when they are
            // first read; read them here so that this is a 400 and not a 500 from inside a controller.
            request.getParameterMap();
        } catch (IllegalStateException e) {
            problems.write(response, ProblemType.INVALID_INPUT, "The query string is not valid");
            return;
        }
        try {
            if (route.access() == Access.CREATE_REQUEST && pendingRoleRequest(response)) {
                return;
            }
        } catch (ApiException e) {
            problems.write(response, e.type(), e.detail());
            return;
        }
        HttpServletRequest effective = request;
        if (route.hasBody()) {
            long length = request.getContentLengthLong();
            if (length > props.maxBodyBytes()) {
                problems.write(response, ProblemType.PAYLOAD_TOO_LARGE,
                        "The request body is larger than " + props.maxBodyBytes() + " bytes");
                return;
            }
            if (!isJson(request.getContentType())) {
                problems.write(response, ProblemType.UNSUPPORTED_MEDIA_TYPE,
                        "The request body must have Content-Type application/json");
                return;
            }
            effective = new LimitedRequest(request, props.maxBodyBytes());
        }
        if (!acceptable(request.getHeaders("Accept"))) {
            problems.write(response, ProblemType.NOT_ACCEPTABLE,
                    "The response is available as application/json or application/problem+json only");
            return;
        }
        chain.doFilter(effective, response);
    }

    private boolean pendingRoleRequest(HttpServletResponse response) throws IOException {
        Caller caller = Caller.current();
        if (usersRoles.hasPendingRoleRequest(caller.sub())) {
            log.event(BusinessLog.ACCESS_DENIED, caller.username()).put("status", 403)
                    .put("operation", "createOnboardingRequest").put("reason", "pending role request").log();
            problems.write(response, ProblemType.ACCESS_DENIED,
                    "The caller has a pending role request and cannot create an onboarding request");
            return true;
        }
        return false;
    }

    static boolean isJson(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return false;
        }
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            return "application".equalsIgnoreCase(type.getType()) && "json".equalsIgnoreCase(type.getSubtype());
        } catch (InvalidMediaTypeException e) {
            return false;
        }
    }

    static boolean acceptable(java.util.Enumeration<String> headers) {
        if (headers == null || !headers.hasMoreElements()) {
            return true;
        }
        boolean any = false;
        while (headers.hasMoreElements()) {
            String header = headers.nextElement();
            if (header == null || header.isBlank()) {
                continue;
            }
            any = true;
            try {
                List<MediaType> types = MediaType.parseMediaTypes(header);
                for (MediaType type : types) {
                    if (type.includes(MediaType.APPLICATION_JSON) || type.includes(PROBLEM_JSON)) {
                        return true;
                    }
                }
            } catch (InvalidMediaTypeException e) {
                return false;
            }
        }
        return !any;
    }

    /** Thrown when a chunked body grows beyond the limit while it is read (Q3: 413). */
    public static class BodyTooLargeException extends IOException {
        public BodyTooLargeException() {
            super("request body too large");
        }
    }

    /** Counts the bytes of the body and stops at the limit. */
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
                ServletInputStream in = super.getInputStream();
                stream = new ServletInputStream() {
                    private long count;

                    @Override
                    public int read() throws IOException {
                        int b = in.read();
                        if (b >= 0 && ++count > limit) {
                            throw new BodyTooLargeException();
                        }
                        return b;
                    }

                    @Override
                    public int read(byte[] buf, int off, int len) throws IOException {
                        int n = in.read(buf, off, len);
                        if (n > 0) {
                            count += n;
                            if (count > limit) {
                                throw new BodyTooLargeException();
                            }
                        }
                        return n;
                    }

                    @Override
                    public boolean isFinished() {
                        return in.isFinished();
                    }

                    @Override
                    public boolean isReady() {
                        return in.isReady();
                    }

                    @Override
                    public void setReadListener(ReadListener listener) {
                        in.setReadListener(listener);
                    }
                };
            }
            return stream;
        }
    }
}
