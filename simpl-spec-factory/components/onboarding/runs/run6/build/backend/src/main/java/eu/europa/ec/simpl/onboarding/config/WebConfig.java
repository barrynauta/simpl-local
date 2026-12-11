package eu.europa.ec.simpl.onboarding.config;

import eu.europa.ec.simpl.onboarding.security.CallerArgumentResolver;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** MVC set-up: caller resolver, CORS for the UI origin, and the security headers of every answer. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final OnboardingProperties props;

    public WebConfig(OnboardingProperties props) {
        this.props = props;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CallerArgumentResolver());
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String origins = props.corsAllowedOrigins();
        if (origins == null || origins.isBlank()) {
            return;
        }
        String[] list = Arrays.stream(origins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
        registry.addMapping("/**")
                .allowedOrigins(list)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }

    /** nosniff, no caching of API answers, no framing. */
    @Bean
    FilterRegistrationBean<Filter> securityHeaders() {
        Filter f = (req, res, chain) -> {
            HttpServletResponse r = (HttpServletResponse) res;
            r.setHeader("X-Content-Type-Options", "nosniff");
            r.setHeader("Cache-Control", "no-store");
            r.setHeader("X-Frame-Options", "DENY");
            chain.doFilter(req, res);
        };
        FilterRegistrationBean<Filter> b = new FilterRegistrationBean<>(f);
        b.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        b.addUrlPatterns("/*");
        return b;
    }
}
