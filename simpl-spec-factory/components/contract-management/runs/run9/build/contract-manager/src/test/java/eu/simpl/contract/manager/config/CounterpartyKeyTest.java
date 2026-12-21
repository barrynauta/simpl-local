package eu.simpl.contract.manager.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.contract.common.security.ApiKeyRegistry;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** D65: no start without an own counter-party key, or with one equal to an inbound or outgoing UI key. */
class CounterpartyKeyTest {

    private static final ApiKeyRegistry INBOUND = new ApiKeyRegistry(Map.of("CONNECTOR", "in-1", "MONITORING", "in-2"));

    @Test
    void refusesMissingOrReusedKeys() {
        assertThatThrownBy(() -> ManagerConfiguration.checkCounterpartyKey(INBOUND, null, "ui"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("required");
        assertThatThrownBy(() -> ManagerConfiguration.checkCounterpartyKey(INBOUND, " ", "ui"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> ManagerConfiguration.checkCounterpartyKey(INBOUND, "in-2", "ui"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("differ");
        assertThatThrownBy(() -> ManagerConfiguration.checkCounterpartyKey(INBOUND, "ui", "ui"))
                .isInstanceOf(IllegalStateException.class);
        assertThatCode(() -> ManagerConfiguration.checkCounterpartyKey(INBOUND, "own", "ui"))
                .doesNotThrowAnyException();
    }
}
