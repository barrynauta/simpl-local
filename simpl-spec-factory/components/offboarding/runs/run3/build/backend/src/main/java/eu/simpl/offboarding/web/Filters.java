package eu.simpl.offboarding.web;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.TextRules;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/** Correlation id (D127), port separation (E106) and the 405 rule (A31). */
@Configuration
public class Filters {
    public static final String CORRELATION_HEADER = "X-Correlation-Id";
    private static final int SECURITY_ORDER = -100;

    /** Current correlation id of the thread (MDC), or a new one. */
    public static String correlationId() {
        String id = MDC.get("correlationId");
        return id != null ? id : UUID.randomUUID().toString();
    }

    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> correlationFilter(OffboardingProperties props) {
        OncePerRequestFilter f = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                    throws ServletException, IOException {
                String given = req.getHeader(CORRELATION_HEADER);
                String id = TextRules.validCorrelationId(given) ? given : UUID.randomUUID().toString();
                MDC.put("correlationId", id);
                MDC.put("traceId", UUID.randomUUID().toString().replace("-", ""));
                res.setHeader(CORRELATION_HEADER, id);
                try {
                    if (portAllows(req, props.managementPort())) {
                        chain.doFilter(req, res);
                    } else {
                        res.sendError(404);
                    }
                } finally {
                    MDC.remove("correlationId");
                    MDC.remove("traceId");
                }
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> reg = new FilterRegistrationBean<>(f);
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return reg;
    }

    static boolean portAllows(HttpServletRequest req, int managementPort) {
        String path = req.getRequestURI();
        boolean managementPath = path.startsWith("/health") || path.equals("/metrics") || path.startsWith("/test/");
        boolean onManagement = req.getLocalPort() == managementPort;
        return onManagement == managementPath;
    }

    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> methodFilter(Problems problems) {
        OncePerRequestFilter f = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                    throws ServletException, IOException {
                Set<String> allowed = Operations.allowed(req.getRequestURI());
                if (allowed != null && !allowed.contains(req.getMethod())) {
                    res.setHeader("Allow", String.join(", ", allowed));
                    problems.write(req, res, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path");
                    return;
                }
                chain.doFilter(req, res);
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> reg = new FilterRegistrationBean<>(f);
        reg.setOrder(SECURITY_ORDER + 1);
        return reg;
    }
}
