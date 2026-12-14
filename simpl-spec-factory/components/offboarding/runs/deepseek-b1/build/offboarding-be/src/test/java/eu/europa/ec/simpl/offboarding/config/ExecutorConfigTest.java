package eu.europa.ec.simpl.offboarding.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import org.junit.jupiter.api.Test;

class ExecutorConfigTest {

    @Test
    void sizesPoolToMaxAgentsPlusTwo() {
        OffboardingProperties props = new OffboardingProperties();
        props.setMaxAgentsPerAttempt(20);
        ExecutorService executor = new ExecutorConfig().agentExecutor(props);
        try {
            assertThat(executor).isInstanceOf(ThreadPoolExecutor.class);
            assertThat(((ThreadPoolExecutor) executor).getCorePoolSize()).isEqualTo(22);
        } finally {
            executor.shutdown();
        }
    }

    @Test
    void floorsNonPositiveMaxAgentsToOne() {
        OffboardingProperties props = new OffboardingProperties();
        props.setMaxAgentsPerAttempt(0);
        ExecutorService executor = new ExecutorConfig().agentExecutor(props);
        try {
            assertThat(((ThreadPoolExecutor) executor).getCorePoolSize()).isEqualTo(3);
        } finally {
            executor.shutdown();
        }
    }
}
