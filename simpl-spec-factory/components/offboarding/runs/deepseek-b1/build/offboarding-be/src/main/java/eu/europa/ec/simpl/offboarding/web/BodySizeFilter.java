package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Rejects a request body larger than the operation accepts with 413 payloadTooLarge (D120, D5 step
 * 3). It runs after the security chain so token (401) and role (403) win; a body that is not
 * application/json is left to the DispatcherServlet to answer 415.
 */
@Component
@Order(-50)
public class BodySizeFilter extends OncePerRequestFilter {

    private final OffboardingProperties props;
    private final Problems problems;
    private final Metrics metrics;
    private final OperationResolver operations;

    public BodySizeFilter(
            OffboardingProperties props, Problems problems, Metrics metrics, OperationResolver operations) {
        this.props = props;
        this.problems = problems;
        this.metrics = metrics;
        this.operations = operations;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String contentType = request.getContentType();
        long length = request.getContentLengthLong();
        boolean jsonBody = contentType == null
                || contentType.startsWith(MediaType.APPLICATION_JSON_VALUE)
                || contentType.startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        if (jsonBody && length > props.getMaxBodySize()) {
            String operation = operations.resolve(request);
            if (operation != null) {
                metrics.refused(operation, "413", ProblemType.PAYLOAD_TOO_LARGE.suffix());
            }
            problems.write(response, ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
            return;
        }
        chain.doFilter(request, response);
    }
}
