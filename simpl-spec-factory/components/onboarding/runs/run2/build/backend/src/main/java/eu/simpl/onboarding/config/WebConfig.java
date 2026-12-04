package eu.simpl.onboarding.config;

import eu.simpl.onboarding.client.UsersRolesClient;
import eu.simpl.onboarding.service.BusinessLog;
import eu.simpl.onboarding.web.ProblemWriter;
import eu.simpl.onboarding.web.RequestChecksFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

/** Servlet filters of the API port: response headers (D26) and the pre-body checks of D5. */
@Configuration
public class WebConfig {

    /** Security filter chain order (SecurityProperties.DEFAULT_FILTER_ORDER) is -100; these run after it. */
    private static final int AFTER_SECURITY = 0;

    @Bean
    FilterRegistrationBean<OncePerRequestFilter> responseHeadersFilter() {
        OncePerRequestFilter filter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                            FilterChain chain) throws ServletException, IOException {
                response.setHeader("X-Content-Type-Options", "nosniff");
                response.setHeader("Cache-Control", "no-store");
                chain.doFilter(request, response);
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> bean = new FilterRegistrationBean<>(filter);
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        bean.addUrlPatterns("/*");
        return bean;
    }

    @Bean
    FilterRegistrationBean<RequestChecksFilter> requestChecksFilter(ProblemWriter problems, OnboardingProperties props,
                                                                    UsersRolesClient usersRoles, BusinessLog log) {
        FilterRegistrationBean<RequestChecksFilter> bean =
                new FilterRegistrationBean<>(new RequestChecksFilter(problems, props, usersRoles, log));
        bean.setOrder(AFTER_SECURITY);
        bean.addUrlPatterns("/*");
        return bean;
    }
}
