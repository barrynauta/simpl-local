package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ForcedRequestStateTest {

    @Test
    void hasExactlyFourValuesInOrder() {
        assertThat(ForcedRequestState.values())
                .containsExactly(
                        ForcedRequestState.PENDING,
                        ForcedRequestState.CONFIRMED,
                        ForcedRequestState.CANCELLED,
                        ForcedRequestState.EXPIRED);
    }

    @Test
    void valueOfRoundTripsEveryName() {
        for (ForcedRequestState state : ForcedRequestState.values()) {
            assertThat(state.name()).isNotBlank();
            assertThat(ForcedRequestState.valueOf(state.name())).isSameAs(state);
        }
    }
}
