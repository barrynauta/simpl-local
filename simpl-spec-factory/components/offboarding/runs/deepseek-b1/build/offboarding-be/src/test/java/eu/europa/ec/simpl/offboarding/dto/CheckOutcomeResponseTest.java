package eu.europa.ec.simpl.offboarding.dto;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import org.junit.jupiter.api.Test;

class CheckOutcomeResponseTest {

    @Test
    void exposesAllComponents() {
        CheckOutcomeResponse response = new CheckOutcomeResponse(Check.ACTIVE_CONTRACTS, CheckOutcome.FAILED, 2);
        assertThat(response.check()).isEqualTo(Check.ACTIVE_CONTRACTS);
        assertThat(response.outcome()).isEqualTo(CheckOutcome.FAILED);
        assertThat(response.activeCount()).isEqualTo(2);
    }

    @Test
    void activeCountMayBeNull() {
        CheckOutcomeResponse response =
                new CheckOutcomeResponse(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.NOT_APPLICABLE, null);
        assertThat(response.activeCount()).isNull();
    }
}
