package eu.europa.ec.simpl.onboarding.config;

import java.time.Clock;
import java.util.concurrent.Executor;
import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.support.ContextPropagatingTaskDecorator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Clock, worker pools and the job lock (E7: framework scheduler with a database lock, short lock time). */
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "${onboarding.job-lock-at-most:PT30S}")
public class AppConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .usingDbTime()
                .build());
    }

    @Bean(name = "evaluationExecutor")
    Executor evaluationExecutor(OnboardingProperties props) {
        return pool("evaluation-", Math.max(1, props.evaluationThreads()), 1000);
    }

    @Bean(name = "mailExecutor")
    Executor mailExecutor() {
        return pool("mail-", 2, 1000);
    }

    private static Executor pool(String prefix, int threads, int queue) {
        ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
        e.setThreadNamePrefix(prefix);
        e.setCorePoolSize(threads);
        e.setMaxPoolSize(threads);
        e.setQueueCapacity(queue);
        e.setTaskDecorator(new ContextPropagatingTaskDecorator());
        e.setWaitForTasksToCompleteOnShutdown(true);
        e.setAwaitTerminationSeconds(15);
        e.initialize();
        return e;
    }
}
