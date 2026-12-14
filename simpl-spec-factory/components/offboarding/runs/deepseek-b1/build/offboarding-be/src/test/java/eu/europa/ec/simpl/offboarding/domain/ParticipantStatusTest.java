package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ParticipantStatusTest {

    @Test
    void hasExactlyThreeValuesInOrder() {
        assertThat(ParticipantStatus.values())
                .containsExactly(ParticipantStatus.ACTIVE, ParticipantStatus.OFFBOARDING, ParticipantStatus.OFFBOARDED);
    }

    @Test
    void valueOfRoundTripsEveryName() {
        for (ParticipantStatus status : ParticipantStatus.values()) {
            assertThat(status.name()).isNotBlank();
            assertThat(ParticipantStatus.valueOf(status.name())).isSameAs(status);
        }
    }
}
