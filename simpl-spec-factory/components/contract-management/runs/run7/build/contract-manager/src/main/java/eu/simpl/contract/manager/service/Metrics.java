package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.domain.Enums.NotificationType;
import eu.simpl.contract.manager.domain.Enums.ValidationResult;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/** Business counters, registered at 0 for every label at start (Q7). */
@Component
public class Metrics {
    private final MeterRegistry registry;

    public Metrics(MeterRegistry registry) {
        this.registry = registry;
        for (ValidationResult r : ValidationResult.values()) {
            validation(r);
        }
        for (NotificationType t : NotificationType.values()) {
            notification(t.name(), "sent");
            notification(t.name(), "failed");
        }
        email("sent");
        email("failed");
        timeout("terminated");
        timeout("failed");
    }

    public Counter validation(ValidationResult result) {
        return registry.counter("contract_validation_results", "result", result.name());
    }

    public Counter notification(String type, String outcome) {
        return registry.counter("contract_connector_notifications", "type", type, "outcome", outcome);
    }

    public Counter email(String outcome) {
        return registry.counter("contract_email_notifications", "outcome", outcome);
    }

    public Counter timeout(String outcome) {
        return registry.counter("contract_establishment_timeouts", "outcome", outcome);
    }
}
