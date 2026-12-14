package eu.europa.ec.simpl.offboarding.observability;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MetricsTest {

    private MeterRegistry registry;
    private Counter counter;
    private Metrics metrics;

    @BeforeEach
    void setUp() {
        registry = mock(MeterRegistry.class);
        counter = mock(Counter.class);
        when(registry.counter(anyString(), any(String[].class))).thenReturn(counter);
        metrics = new Metrics(registry);
    }

    @Test
    void attemptIncrementsResultCounter() {
        metrics.attempt(OffboardingResult.COMPLETED);
        verify(registry).counter("offboarding_attempts_total", "result", "COMPLETED");
        verify(counter).increment();
    }

    @Test
    void refusedIncrementsCounterWithOperationStatusAndReasonTags() {
        metrics.refused("offboardParticipant", "400", "invalidInput");
        verify(registry)
                .counter(
                        "offboarding_refused_requests_total",
                        "operation",
                        "offboardParticipant",
                        "status",
                        "400",
                        "reason",
                        "invalidInput");
        verify(counter).increment();
    }

    @Test
    void jobRunIncrementsRunsCounter() {
        metrics.jobRun("expiry");
        verify(registry).counter("offboarding_job_runs_total", "job", "expiry");
        verify(counter).increment();
    }

    @Test
    void jobItemIncrementsItemsCounter() {
        metrics.jobItem("relay");
        verify(registry).counter("offboarding_job_items_total", "job", "relay");
        verify(counter).increment();
    }

    @Test
    void jobFailureIncrementsFailuresCounter() {
        metrics.jobFailure("recovery");
        verify(registry).counter("offboarding_job_failures_total", "job", "recovery");
        verify(counter).increment();
    }
}
