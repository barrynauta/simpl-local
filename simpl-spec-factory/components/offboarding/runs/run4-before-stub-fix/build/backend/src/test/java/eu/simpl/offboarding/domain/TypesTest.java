package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.offboarding.domain.Types.Result;
import org.junit.jupiter.api.Test;

class TypesTest {
    @Test
    void enumsExist() {
        assertThat(Result.values()).hasSize(4);
        assertThat(Types.ParticipantStatus.valueOf("OFFBOARDING")).isNotNull();
        assertThat(Types.RequestState.values()).hasSize(4);
        assertThat(Types.NotificationState.values()).hasSize(4);
    }
}
