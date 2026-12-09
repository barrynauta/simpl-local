package eu.simpl.onboarding.config;

import eu.simpl.onboarding.web.CallerResolver;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final CallerResolver callerResolver;
    private final OnboardingProperties props;

    public WebConfig(CallerResolver callerResolver, OnboardingProperties props) {
        this.callerResolver = callerResolver;
        this.props = props;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(callerResolver);
    }

    /** CORS: origins from ONBOARDING_CORS_ALLOWED_ORIGINS, none by default (D26). */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        List<String> origins = props.corsAllowedOrigins() == null ? List.of()
                : props.corsAllowedOrigins().stream().filter(s -> s != null && !s.isBlank()).toList();
        if (!origins.isEmpty()) {
            registry.addMapping("/**")
                    .allowedOrigins(origins.toArray(String[]::new))
                    .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                    .allowedHeaders("Authorization", "Content-Type", "Accept", "traceparent")
                    .maxAge(600);
        }
    }

    /** Bounded worker pool for rule evaluation and e-mail sending (graceful degradation: callers never wait). */
    @Bean(name = "workerExecutor")
    public Executor workerExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(4);
        ex.setMaxPoolSize(8);
        ex.setQueueCapacity(1000);
        ex.setThreadNamePrefix("worker-");
        ex.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        ex.setWaitForTasksToCompleteOnShutdown(true);
        ex.setAwaitTerminationSeconds(15);
        ex.initialize();
        return ex;
    }
}
