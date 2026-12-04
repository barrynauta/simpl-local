package eu.simpl.onboarding.config;

import eu.simpl.onboarding.common.AcceptHeaderInterceptor;
import eu.simpl.onboarding.common.ProblemResponses;
import eu.simpl.onboarding.common.RequestSizeLimitFilter;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** MVC wiring: the 406 interceptor, the 413 filter after the security chain, and the clock. */
@Configuration
@EnableConfigurationProperties(OnboardingProperties.class)
public class WebConfig implements WebMvcConfigurer {

    /** Spring Security's filter chain runs at order -100; the size limit runs after it (401 and 403 come first). */
    private static final int SIZE_FILTER_ORDER = 0;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AcceptHeaderInterceptor());
    }

    @Bean
    FilterRegistrationBean<RequestSizeLimitFilter> requestSizeLimitFilter(
            OnboardingProperties properties, ProblemResponses problems) {
        FilterRegistrationBean<RequestSizeLimitFilter> registration =
                new FilterRegistrationBean<>(new RequestSizeLimitFilter(properties.maxBodyBytes(), problems));
        registration.setOrder(SIZE_FILTER_ORDER);
        registration.addUrlPatterns("/v1/*", "/tier1/*");
        return registration;
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
