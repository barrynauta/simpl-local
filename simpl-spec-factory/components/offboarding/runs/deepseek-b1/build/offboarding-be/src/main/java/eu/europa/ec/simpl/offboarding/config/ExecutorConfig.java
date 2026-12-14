package eu.europa.ec.simpl.offboarding.config;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The bounded executor for the parallel agent and Catalogue calls (Q103, D124). */
@Configuration
public class ExecutorConfig {

    @Bean(destroyMethod = "shutdownNow")
    public ExecutorService agentExecutor(OffboardingProperties props) {
        // One thread for each parallel agent call, one for the contract check and one for the
        // resource description check (D124, D152). Daemon threads so a SIGTERM does not wait for
        // a slow check to finish: the attempt is closed later by the recovery job (OFFB-9 AC11).
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "offboarding-check");
            thread.setDaemon(true);
            return thread;
        };
        return Executors.newFixedThreadPool(Math.max(1, props.getMaxAgentsPerAttempt()) + 2, factory);
    }
}
