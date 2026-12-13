package eu.europa.ec.simpl.schemamanager.store;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/** Readiness of the triple store: the backend is not ready while Fuseki does not answer. */
@Component("fuseki")
public class FusekiHealthIndicator implements HealthIndicator {

    private final SchemaRepository repository;

    /**
     * @param repository the schema repository
     */
    public FusekiHealthIndicator(SchemaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Health health() {
        try {
            return repository.isAvailable()
                    ? Health.up().build()
                    : Health.down().build();
        } catch (RuntimeException e) {
            return Health.down().withDetail("reason", "store unreachable").build();
        }
    }
}
