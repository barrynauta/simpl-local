package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OffboardingResultTest {

    @Test
    void hasExactlyFourValuesInOrder() {
        assertThat(OffboardingResult.values())
                .containsExactly(
                        OffboardingResult.COMPLETED,
                        OffboardingResult.FORCED,
                        OffboardingResult.STOPPED,
                        OffboardingResult.INTERRUPTED);
    }

    @Test
    void valueOfRoundTripsEveryName() {
        for (OffboardingResult result : OffboardingResult.values()) {
            assertThat(result.name()).isNotBlank();
            assertThat(OffboardingResult.valueOf(result.name())).isSameAs(result);
        }
    }
}
