package eu.europa.ec.simpl.onboarding.config;

import eu.europa.ec.simpl.onboarding.web.AdminAuditInterceptor;
import eu.europa.ec.simpl.onboarding.web.CallerResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Caller resolution and CORS (D26: allowed origins from ONBOARDING_CORS_ALLOWED_ORIGINS, default none). */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final CallerResolver callerResolver;
    private final OnboardingProperties properties;
    private final AdminAuditInterceptor adminAudit;

    public WebConfig(CallerResolver callerResolver, OnboardingProperties properties, AdminAuditInterceptor adminAudit) {
        this.callerResolver = callerResolver;
        this.properties = properties;
        this.adminAudit = adminAudit;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAudit);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(callerResolver);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        List<String> origins = properties.corsAllowedOrigins() == null
                ? List.of()
                : properties.corsAllowedOrigins().stream()
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList();
        if (!origins.isEmpty()) {
            registry.addMapping("/**")
                    .allowedOrigins(origins.toArray(String[]::new))
                    .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                    .allowedHeaders("*")
                    .maxAge(3600);
        }
    }
}
