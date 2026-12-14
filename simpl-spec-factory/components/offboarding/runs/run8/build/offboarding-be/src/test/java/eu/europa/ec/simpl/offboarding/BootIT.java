package eu.europa.ec.simpl.offboarding;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BootIT extends IntegrationTestBase {

    @Test
    void startsAndCreatesTheSchema() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM attempt_start", Integer.class))
                .isNotNegative();
    }
}
