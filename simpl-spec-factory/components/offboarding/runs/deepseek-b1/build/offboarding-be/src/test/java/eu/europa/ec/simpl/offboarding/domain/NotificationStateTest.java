package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NotificationStateTest {

    @Test
    void hasExactlyFourValuesInOrder() {
        assertThat(NotificationState.values())
                .containsExactly(
                        NotificationState.NOT_APPLICABLE,
                        NotificationState.QUEUED,
                        NotificationState.SENT,
                        NotificationState.NO_ADDRESS);
    }

    @Test
    void valueOfRoundTripsEveryName() {
        for (NotificationState state : NotificationState.values()) {
            assertThat(state.name()).isNotBlank();
            assertThat(NotificationState.valueOf(state.name())).isSameAs(state);
        }
    }
}
