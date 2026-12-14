package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CheckOutcomeTest {

    @Test
    void hasExactlyFourValuesInOrder() {
        assertThat(CheckOutcome.values())
                .containsExactly(
                        CheckOutcome.PASSED,
                        CheckOutcome.FAILED,
                        CheckOutcome.NOT_POSSIBLE,
                        CheckOutcome.NOT_APPLICABLE);
    }

    @Test
    void valueOfRoundTripsEveryName() {
        for (CheckOutcome outcome : CheckOutcome.values()) {
            assertThat(outcome.name()).isNotBlank();
            assertThat(CheckOutcome.valueOf(outcome.name())).isSameAs(outcome);
        }
    }
}
