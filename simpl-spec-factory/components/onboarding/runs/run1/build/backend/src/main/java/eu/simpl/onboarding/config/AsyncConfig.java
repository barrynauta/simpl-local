package eu.simpl.onboarding.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.support.ContextPropagatingTaskDecorator;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Bounded worker pools (decision Q3, rule NFR-05): evaluation at most 8 threads with a queue of 1,000; mail 2 threads
 * with a queue of 1,000. The trace context travels to the worker threads (decision D30).
 */
@Configuration
@EnableScheduling
public class AsyncConfig {

    @Bean(name = "evaluationExecutor", destroyMethod = "shutdown")
    ThreadPoolTaskExecutor evaluationExecutor() {
        return pool("evaluation-", 8, 1000);
    }

    @Bean(name = "mailExecutor", destroyMethod = "shutdown")
    ThreadPoolTaskExecutor mailExecutor() {
        return pool("mail-", 2, 1000);
    }

    private static ThreadPoolTaskExecutor pool(String prefix, int threads, int queue) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix(prefix);
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(queue);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(15);
        executor.setTaskDecorator(new ContextPropagatingTaskDecorator());
        executor.initialize();
        return executor;
    }
}
