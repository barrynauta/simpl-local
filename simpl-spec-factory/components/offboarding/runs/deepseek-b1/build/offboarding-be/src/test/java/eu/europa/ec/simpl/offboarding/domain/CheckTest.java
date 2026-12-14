package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CheckTest {

    @Test
    void hasExactlyTwoValuesInOrder() {
        assertThat(Check.values()).containsExactly(Check.ACTIVE_CONTRACTS, Check.ACTIVE_RESOURCE_DESCRIPTIONS);
    }

    @Test
    void valueOfRoundTripsEveryName() {
        for (Check check : Check.values()) {
            assertThat(check.name()).isNotBlank();
            assertThat(Check.valueOf(check.name())).isSameAs(check);
        }
    }
}
