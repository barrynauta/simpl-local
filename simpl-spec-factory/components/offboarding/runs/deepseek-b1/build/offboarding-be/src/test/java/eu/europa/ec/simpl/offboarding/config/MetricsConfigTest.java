package eu.europa.ec.simpl.offboarding.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;

class MetricsConfigTest {

    @Test
    void registersEveryLabelCombinationAtZero() throws Exception {
        MeterRegistry registry = mock(MeterRegistry.class);
        Counter counter = mock(Counter.class);
        when(registry.counter(anyString(), any(String[].class))).thenReturn(counter);

        new MetricsConfig().registerMetrics(registry).run(mock(ApplicationArguments.class));

        verify(registry)
                .counter(
                        "offboarding_refused_requests_total",
                        "operation",
                        "offboardParticipant",
                        "status",
                        "400",
                        "reason",
                        "invalidInput");
        verify(registry).counter("offboarding_attempts_total", "result", "COMPLETED");
        verify(registry).counter("offboarding_attempts_total", "result", "FORCED");
        verify(registry).counter("offboarding_attempts_total", "result", "STOPPED");
        verify(registry).counter("offboarding_attempts_total", "result", "INTERRUPTED");
        verify(registry).counter("offboarding_job_runs_total", "job", "expiry");
        verify(registry).counter("offboarding_job_items_total", "job", "expiry");
        verify(registry).counter("offboarding_job_failures_total", "job", "expiry");
        verify(registry).counter("offboarding_job_runs_total", "job", "retention");

        // 6 operations x 11 statuses x 13 reasons + 4 results + 4 jobs x 3 counters = 874.
        verify(counter, times(874)).increment(0.0);
    }
}
