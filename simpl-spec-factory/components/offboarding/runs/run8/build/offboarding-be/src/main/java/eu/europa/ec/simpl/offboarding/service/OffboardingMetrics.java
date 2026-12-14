package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Metrics of D139 and D144 on the management port, registered at 0 at start for every label the specs name.
 */
@Component
public class OffboardingMetrics {

    public static final List<String> OPERATIONS = List.of(
            "offboardParticipant",
            "getOffboarding",
            "createForcedOffboardingRequest",
            "listForcedOffboardingRequests",
            "confirmForcedOffboardingRequest",
            "cancelForcedOffboardingRequest",
            "unknown");
    public static final List<String> JOBS = List.of("expiry", "recovery", "relay", "retention");

    private final MeterRegistry registry;

    public OffboardingMetrics(MeterRegistry registry) {
        this.registry = registry;
        for (String operation : OPERATIONS) {
            for (ProblemType type : ProblemType.values()) {
                refused(operation, type);
            }
        }
        for (OffboardingResult result : OffboardingResult.values()) {
            attempts(result);
        }
        for (String job : JOBS) {
            jobCounter("offboarding.job.runs", job);
            jobCounter("offboarding.job.items", job);
            jobCounter("offboarding.job.failures", job);
        }
    }

    private Counter refused(String operation, ProblemType type) {
        return Counter.builder("offboarding.refused.requests")
                .description("Refused calls by operation, status and problem type (D113, D144)")
                .tag("operation", operation)
                .tag("status", String.valueOf(type.status()))
                .tag("reason", type.code())
                .register(registry);
    }

    private Counter attempts(OffboardingResult result) {
        return Counter.builder("offboarding.attempts")
                .description("Recorded off-boarding attempts by result")
                .tag("result", result.name())
                .register(registry);
    }

    private Counter jobCounter(String name, String job) {
        return Counter.builder(name).tag("job", job).register(registry);
    }

    public void refusal(String operation, ProblemType type) {
        refused(OPERATIONS.contains(operation) ? operation : "unknown", type).increment();
    }

    public void attempt(OffboardingResult result) {
        attempts(result).increment();
    }

    public void jobRun(String job) {
        jobCounter("offboarding.job.runs", job).increment();
    }

    public void jobItems(String job, int items) {
        jobCounter("offboarding.job.items", job).increment(items);
    }

    public void jobFailure(String job) {
        jobCounter("offboarding.job.failures", job).increment();
    }
}
