package eu.europa.ec.simpl.offboarding.observability;

import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/** The counters of D139 and D144, with the labels registered at 0 in {@code MetricsConfig}. */
@Component
public class Metrics {

    private final MeterRegistry registry;

    public Metrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void attempt(OffboardingResult result) {
        registry.counter("offboarding_attempts_total", "result", result.name()).increment();
    }

    public void refused(String operation, String status, String reason) {
        registry.counter(
                        "offboarding_refused_requests_total",
                        "operation",
                        operation,
                        "status",
                        status,
                        "reason",
                        reason)
                .increment();
    }

    public void jobRun(String job) {
        registry.counter("offboarding_job_runs_total", "job", job).increment();
    }

    public void jobItem(String job) {
        registry.counter("offboarding_job_items_total", "job", job).increment();
    }

    public void jobFailure(String job) {
        registry.counter("offboarding_job_failures_total", "job", job).increment();
    }
}
