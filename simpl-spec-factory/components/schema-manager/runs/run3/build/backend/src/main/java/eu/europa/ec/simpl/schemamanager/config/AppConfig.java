package eu.europa.ec.simpl.schemamanager.config;

import eu.europa.ec.simpl.schemamanager.store.StoreClient;
import java.time.Clock;
import java.util.concurrent.Executor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Shared beans: clock, bounded executor of the Provider e-mails, store health. */
@Configuration
@EnableConfigurationProperties(SchemaManagerProperties.class)
public class AppConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * Bounded executor for Provider e-mails (NFR-05): 2 threads, a queue of 500; beyond that a task is
     * refused and logged. It finishes queued work on shutdown for up to 20 s.
     *
     * @return the executor
     */
    @Bean(name = "notificationExecutor")
    Executor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("provider-mail-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.initialize();
        return executor;
    }

    /**
     * Readiness includes the store: the service is ready when Fuseki answers.
     *
     * @param store the store client
     * @return the health indicator
     */
    @Bean
    HealthIndicator storeHealthIndicator(StoreClient store) {
        return () -> store.isAvailable()
                ? Health.up().withDetail("store", "available").build()
                : Health.down().withDetail("store", "unavailable").build();
    }
}
