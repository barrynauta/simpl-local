package eu.europa.ec.simpl.offboarding.client;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class AgentCircuitBreakerTest {

    private final OffboardingProperties props = new OffboardingProperties();
    private final AgentCircuitBreaker breaker = new AgentCircuitBreaker(props);

    @Test
    void isClosedInitially() {
        assertThat(breaker.isOpen("agent-1")).isFalse();
    }

    @Test
    void staysClosedBelowTheFailureThreshold() {
        props.setBreakerFailures(3);
        breaker.failure("agent-1");
        breaker.failure("agent-1");
        assertThat(breaker.isOpen("agent-1")).isFalse();
    }

    @Test
    void opensAfterTheConfiguredNumberOfFailures() {
        props.setBreakerFailures(2);
        breaker.failure("agent-1");
        breaker.failure("agent-1");
        assertThat(breaker.isOpen("agent-1")).isTrue();
    }

    @Test
    void closesAgainAfterTheOpenPeriodExpires() throws InterruptedException {
        props.setBreakerFailures(1);
        props.setBreakerOpen(Duration.ofMillis(40));
        breaker.failure("agent-1");
        assertThat(breaker.isOpen("agent-1")).isTrue();
        Thread.sleep(120);
        assertThat(breaker.isOpen("agent-1")).isFalse();
    }

    @Test
    void aSuccessResetsTheFailureCount() {
        props.setBreakerFailures(2);
        breaker.failure("agent-1");
        breaker.success("agent-1");
        breaker.failure("agent-1");
        assertThat(breaker.isOpen("agent-1")).isFalse();
    }

    @Test
    void aSuccessClosesAnOpenCircuit() {
        props.setBreakerFailures(1);
        props.setBreakerOpen(Duration.ofSeconds(60));
        breaker.failure("agent-1");
        assertThat(breaker.isOpen("agent-1")).isTrue();
        breaker.success("agent-1");
        assertThat(breaker.isOpen("agent-1")).isFalse();
    }
}
