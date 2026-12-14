package eu.europa.ec.simpl.onboarding.web;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Sets X-Content-Type-Options: nosniff and Cache-Control: no-store on every answer (D26), and refuses a body above the
 * configured limit with 413 before it is read (THREAT-MODEL: oversized bodies).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ResponseHeadersFilter extends OncePerRequestFilter {

    private final long maxBodyBytes;

    public ResponseHeadersFilter(OnboardingProperties properties) {
        this.maxBodyBytes = properties.maxBodyBytes();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "no-store");
        long length = request.getContentLengthLong();
        if (length > maxBodyBytes) {
            ProblemWriter.write(response, 413, "The request body is larger than " + maxBodyBytes + " bytes");
            return;
        }
        chain.doFilter(request, response);
    }
}
