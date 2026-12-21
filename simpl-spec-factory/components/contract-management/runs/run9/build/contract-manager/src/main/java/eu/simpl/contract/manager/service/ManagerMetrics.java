package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.domain.ValidationResult;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Business counters, registered at 0 for every label at start (Q7). */
@Component
public class ManagerMetrics {

    static final List<String> NOTIFICATION_TYPES = List.of(
            "EXISTENCE_CHECK_COMPLETED",
            "OFFER_CREATED",
            "USAGE_CONTRACT_OFFER_SIGNED",
            "USAGE_CONTRACT_SIGNED",
            "USAGE_CONTRACT_CONFIRMED",
            "VALIDATION_FAILED",
            "NEGOTIATION_TERMINATED");
    static final List<String> OUTCOMES = List.of("delivered", "retried", "abandoned");

    private final Map<ValidationResult, Counter> validations = new EnumMap<>(ValidationResult.class);
    private final Map<String, Counter> notifications = new HashMap<>();
    private final Map<String, Counter> emails = new HashMap<>();

    public ManagerMetrics(MeterRegistry registry) {
        for (ValidationResult result : ValidationResult.values()) {
            validations.put(
                    result,
                    Counter.builder("contract.validation.results")
                            .tag("result", result.name())
                            .register(registry));
        }
        for (String type : NOTIFICATION_TYPES) {
            for (String outcome : OUTCOMES) {
                notifications.put(
                        type + outcome,
                        Counter.builder("contract.connector.notifications")
                                .tag("type", type)
                                .tag("outcome", outcome)
                                .register(registry));
            }
        }
        for (String outcome : List.of("published", "failed", "no_recipient")) {
            emails.put(
                    outcome,
                    Counter.builder("contract.email.notifications")
                            .tag("outcome", outcome)
                            .register(registry));
        }
    }

    public void validation(ValidationResult result) {
        validations.get(result).increment();
    }

    public void notification(String type, String outcome) {
        Counter counter = notifications.get(type + outcome);
        if (counter != null) {
            counter.increment();
        }
    }

    public void email(String outcome) {
        emails.get(outcome).increment();
    }
}
