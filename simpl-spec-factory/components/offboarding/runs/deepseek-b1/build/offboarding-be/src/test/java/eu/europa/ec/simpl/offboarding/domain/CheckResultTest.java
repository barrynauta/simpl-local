package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CheckResultTest {

    @Test
    void exposesAllComponents() {
        CheckResult result = new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.FAILED, 3);
        assertThat(result.check()).isEqualTo(Check.ACTIVE_CONTRACTS);
        assertThat(result.outcome()).isEqualTo(CheckOutcome.FAILED);
        assertThat(result.activeCount()).isEqualTo(3);
    }

    @Test
    void activeCountMayBeNull() {
        CheckResult result = new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.PASSED, null);
        assertThat(result.activeCount()).isNull();
    }

    @Test
    void hasRecordValueSemantics() {
        CheckResult a = new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.FAILED, 3);
        CheckResult b = new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.FAILED, 3);
        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
        assertThat(a.toString()).contains("ACTIVE_CONTRACTS", "FAILED");
    }
}
