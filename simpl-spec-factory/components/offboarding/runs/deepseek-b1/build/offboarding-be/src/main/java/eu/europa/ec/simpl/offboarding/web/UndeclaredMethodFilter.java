package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.stream.Collectors;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * TRACE is the one method the dispatcher never sees: {@code HttpServlet} echoes it back with 200.
 * This filter runs after the security chain (so token and role come first, D153) and answers 405
 * methodNotAllowed in the problem form, exactly as the dispatcher does for every other undeclared
 * method (D142, D153).
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class UndeclaredMethodFilter extends OncePerRequestFilter {

    private final RequestMappingHandlerMapping handlerMapping;
    private final Problems problems;
    private final Metrics metrics;
    private final OperationResolver operations;

    public UndeclaredMethodFilter(
            RequestMappingHandlerMapping handlerMapping,
            Problems problems,
            Metrics metrics,
            OperationResolver operations) {
        this.handlerMapping = handlerMapping;
        this.problems = problems;
        this.metrics = metrics;
        this.operations = operations;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!"TRACE".equals(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        String allow = "";
        boolean knownPath = false;
        try {
            HandlerExecutionChain mapped = handlerMapping.getHandler(request);
            knownPath = mapped != null;
        } catch (HttpRequestMethodNotSupportedException ex) {
            knownPath = true;
            allow = ex.getSupportedHttpMethods() == null
                    ? ""
                    : ex.getSupportedHttpMethods().stream()
                            .map(Object::toString)
                            .collect(Collectors.joining(", "));
        } catch (Exception ex) {
            knownPath = false;
        }
        if (!knownPath) {
            problems.write(response, ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist");
            return;
        }
        String operation = operations.resolve(request);
        if (operation != null) {
            metrics.refused(operation, "405", ProblemType.METHOD_NOT_ALLOWED.suffix());
        }
        if (!allow.isBlank()) {
            response.setHeader(HttpHeaders.ALLOW, allow);
        }
        problems.write(response, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path");
    }
}
