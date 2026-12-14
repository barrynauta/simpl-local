package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers every metric label at 0 at startup (m28, D139, D144): the refused-call counter for each
 * operation, status and reason, the attempt counter for each result, and the job counters for each
 * job, so the management port shows them before the first event.
 */
@Configuration
public class MetricsConfig {

    static final List<String> OPERATIONS = List.of(
            "offboardParticipant",
            "getOffboarding",
            "createForcedOffboardingRequest",
            "listForcedOffboardingRequests",
            "confirmForcedOffboardingRequest",
            "cancelForcedOffboardingRequest");

    static final List<String> STATUSES =
            List.of("400", "401", "403", "404", "405", "406", "409", "413", "415", "500", "503");

    static final List<String> REASONS = List.of(
            "invalidInput",
            "authenticationRequired",
            "accessDenied",
            "resourceNotFound",
            "notAcceptable",
            "methodNotAllowed",
            "invalidState",
            "resourceInUse",
            "sameOperator",
            "payloadTooLarge",
            "unsupportedMediaType",
            "internalError",
            "dependencyUnavailable");

    static final List<String> JOBS = List.of("expiry", "recovery", "relay", "retention");

    @Bean
    public ApplicationRunner registerMetrics(MeterRegistry registry) {
        return args -> {
            for (String operation : OPERATIONS) {
                for (String status : STATUSES) {
                    for (String reason : REASONS) {
                        registry.counter(
                                        "offboarding_refused_requests_total",
                                        "operation",
                                        operation,
                                        "status",
                                        status,
                                        "reason",
                                        reason)
                                .increment(0);
                    }
                }
            }
            for (OffboardingResult result : OffboardingResult.values()) {
                registry.counter("offboarding_attempts_total", "result", result.name())
                        .increment(0);
            }
            for (String job : JOBS) {
                registry.counter("offboarding_job_runs_total", "job", job).increment(0);
                registry.counter("offboarding_job_items_total", "job", job).increment(0);
                registry.counter("offboarding_job_failures_total", "job", job).increment(0);
            }
        };
    }
}
