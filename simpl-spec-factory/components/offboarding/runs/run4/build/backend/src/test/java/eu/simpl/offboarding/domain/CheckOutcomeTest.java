package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.offboarding.domain.Types.Check;
import eu.simpl.offboarding.domain.Types.Outcome;
import org.junit.jupiter.api.Test;

class CheckOutcomeTest {

    @Test
    void failedNeedsPositiveCount() {
        assertThatThrownBy(() -> new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.FAILED, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.FAILED, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.FAILED, 1).activeCount()).isEqualTo(1);
    }

    @Test
    void nonFailedDropsCount() {
        CheckOutcome outcome = new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.PASSED, 5);
        assertThat(outcome.activeCount()).isNull();
        assertThat(CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    }

    @Test
    void failedFactory() {
        CheckOutcome outcome = CheckOutcome.failed(Check.ACTIVE_CONTRACTS, 3);
        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.activeCount()).isEqualTo(3);
        assertThat(outcome.check()).isEqualTo(Check.ACTIVE_CONTRACTS);
    }

    @Test
    void fromCount() {
        assertThat(CheckOutcome.fromCount(Check.ACTIVE_CONTRACTS, 0).outcome()).isEqualTo(Outcome.PASSED);
        assertThat(CheckOutcome.fromCount(Check.ACTIVE_CONTRACTS, -4).outcome()).isEqualTo(Outcome.PASSED);
        CheckOutcome one = CheckOutcome.fromCount(Check.ACTIVE_CONTRACTS, 1);
        assertThat(one.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(one.activeCount()).isEqualTo(1);
        assertThat(CheckOutcome.fromCount(Check.ACTIVE_CONTRACTS, 10_000_000_000L).activeCount()).isEqualTo(Integer.MAX_VALUE);
    }
}
