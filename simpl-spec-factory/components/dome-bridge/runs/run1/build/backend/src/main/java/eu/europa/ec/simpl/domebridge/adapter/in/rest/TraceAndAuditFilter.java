package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import eu.europa.ec.simpl.domebridge.application.port.AuditLog;
import eu.europa.ec.simpl.domebridge.support.TraceContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** First filter: opens the trace, and after the call writes its audit entry, refused calls included (D25, D31). */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class TraceAndAuditFilter extends OncePerRequestFilter {

    private final AuditLog audit;

    TraceAndAuditFilter(AuditLog audit) {
        this.audit = audit;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        TraceContext.open(request.getHeader(TraceContext.HEADER));
        boolean completed = false;
        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            record(request, completed ? response.getStatus() : HttpStatus.INTERNAL_SERVER_ERROR.value());
            TraceContext.close();
        }
    }

    private void record(HttpServletRequest request, int status) {
        Optional<ApiOperation> operation =
                ApiOperation.of(request.getMethod(), request.getRequestURI()).filter(ApiOperation::isChanging);
        if (operation.isPresent()) {
            String target = RequestFacts.target(request);
            audit.record(
                    RequestFacts.user(request),
                    operation.get().operationId(),
                    target == null ? operation.get().resource() : target,
                    resultOf(status));
        }
    }

    private static AuditLog.Result resultOf(int status) {
        if (status == HttpStatus.ACCEPTED.value()) {
            return AuditLog.Result.ACCEPTED;
        }
        return status < HttpStatus.BAD_REQUEST.value() ? AuditLog.Result.SUCCESS : AuditLog.Result.FAILURE;
    }
}
