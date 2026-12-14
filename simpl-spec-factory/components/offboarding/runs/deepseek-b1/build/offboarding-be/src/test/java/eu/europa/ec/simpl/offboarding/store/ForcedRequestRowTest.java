package eu.europa.ec.simpl.offboarding.store;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ForcedRequestRowTest {

    @Test
    void exposesAllComponents() {
        UUID id = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        UUID basedOn = UUID.randomUUID();
        UUID offboardingId = UUID.randomUUID();
        Instant requestedAt = Instant.parse("2026-01-01T10:00:00Z");
        Instant expiresAt = Instant.parse("2026-01-04T10:00:00Z");

        ForcedRequestRow row = new ForcedRequestRow(
                id,
                participantId,
                ForcedRequestState.PENDING,
                "reason",
                basedOn,
                "requester",
                requestedAt,
                expiresAt,
                "confirmer",
                offboardingId,
                "canceller");

        assertThat(row.id()).isEqualTo(id);
        assertThat(row.participantId()).isEqualTo(participantId);
        assertThat(row.state()).isEqualTo(ForcedRequestState.PENDING);
        assertThat(row.reason()).isEqualTo("reason");
        assertThat(row.basedOnOffboardingId()).isEqualTo(basedOn);
        assertThat(row.requestedBy()).isEqualTo("requester");
        assertThat(row.requestedAt()).isEqualTo(requestedAt);
        assertThat(row.expiresAt()).isEqualTo(expiresAt);
        assertThat(row.confirmedBy()).isEqualTo("confirmer");
        assertThat(row.offboardingId()).isEqualTo(offboardingId);
        assertThat(row.cancelledBy()).isEqualTo("canceller");
    }

    @Test
    void nullableMembersMayBeNull() {
        ForcedRequestRow row = new ForcedRequestRow(
                UUID.randomUUID(),
                UUID.randomUUID(),
                ForcedRequestState.PENDING,
                "reason",
                null,
                "requester",
                Instant.now(),
                Instant.now(),
                null,
                null,
                null);
        assertThat(row.basedOnOffboardingId()).isNull();
        assertThat(row.confirmedBy()).isNull();
        assertThat(row.offboardingId()).isNull();
        assertThat(row.cancelledBy()).isNull();
    }
}
