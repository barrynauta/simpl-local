package eu.europa.ec.simpl.offboarding.dto;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ParticipantStateResponseTest {

    @Test
    void exposesAllComponents() {
        UUID id = UUID.randomUUID();
        ParticipantStateResponse response = new ParticipantStateResponse(id, ParticipantStatus.OFFBOARDED);
        assertThat(response.id()).isEqualTo(id);
        assertThat(response.status()).isEqualTo(ParticipantStatus.OFFBOARDED);
    }
}
