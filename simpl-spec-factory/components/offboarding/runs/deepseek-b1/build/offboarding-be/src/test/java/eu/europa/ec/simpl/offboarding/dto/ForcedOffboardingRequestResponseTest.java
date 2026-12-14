package eu.europa.ec.simpl.offboarding.dto;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ForcedOffboardingRequestResponseTest {

    @Test
    void exposesAllComponents() {
        UUID id = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        UUID basedOn = UUID.randomUUID();
        UUID offboardingId = UUID.randomUUID();
        Instant requestedAt = Instant.parse("2026-01-01T10:00:00Z");
        Instant expiresAt = Instant.parse("2026-01-04T10:00:00Z");

        ForcedOffboardingRequestResponse response = new ForcedOffboardingRequestResponse(
                id,
                participantId,
                ForcedRequestState.CONFIRMED,
                "reason",
                basedOn,
                "requester",
                requestedAt,
                expiresAt,
                "confirmer",
                offboardingId,
                "canceller");

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.participantId()).isEqualTo(participantId);
        assertThat(response.state()).isEqualTo(ForcedRequestState.CONFIRMED);
        assertThat(response.reason()).isEqualTo("reason");
        assertThat(response.basedOnOffboardingId()).isEqualTo(basedOn);
        assertThat(response.requestedBy()).isEqualTo("requester");
        assertThat(response.requestedAt()).isEqualTo(requestedAt);
        assertThat(response.expiresAt()).isEqualTo(expiresAt);
        assertThat(response.confirmedBy()).isEqualTo("confirmer");
        assertThat(response.offboardingId()).isEqualTo(offboardingId);
        assertThat(response.cancelledBy()).isEqualTo("canceller");
    }
}
