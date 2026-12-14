package eu.europa.ec.simpl.offboarding.store;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AttemptEndRowTest {

    @Test
    void exposesAllComponents() {
        UUID attemptId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        Instant finishedAt = Instant.parse("2026-01-01T10:05:00Z");
        UUID disabled = UUID.randomUUID();
        List<UUID> disabledUserIds = List.of(disabled);

        AttemptEndRow row = new AttemptEndRow(
                attemptId,
                participantId,
                OffboardingResult.COMPLETED,
                ParticipantStatus.OFFBOARDED,
                finishedAt,
                2,
                0,
                1,
                disabledUserIds,
                0,
                true,
                "none",
                false);

        assertThat(row.attemptId()).isEqualTo(attemptId);
        assertThat(row.participantId()).isEqualTo(participantId);
        assertThat(row.result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(row.participantStatus()).isEqualTo(ParticipantStatus.OFFBOARDED);
        assertThat(row.finishedAt()).isEqualTo(finishedAt);
        assertThat(row.revokedCredentials()).isEqualTo(2);
        assertThat(row.failedRevocations()).isZero();
        assertThat(row.disabledAccounts()).isEqualTo(1);
        assertThat(row.disabledUserIds()).isEqualTo(disabledUserIds);
        assertThat(row.failedAccounts()).isZero();
        assertThat(row.recovered()).isTrue();
        assertThat(row.interruptionReason()).isEqualTo("none");
        assertThat(row.voided()).isFalse();
    }

    @Test
    void voidedMayBeTrueAndInterruptionReasonNull() {
        AttemptEndRow row = new AttemptEndRow(
                UUID.randomUUID(),
                UUID.randomUUID(),
                OffboardingResult.INTERRUPTED,
                ParticipantStatus.OFFBOARDING,
                Instant.now(),
                0,
                1,
                0,
                List.of(),
                1,
                false,
                null,
                true);
        assertThat(row.voided()).isTrue();
        assertThat(row.interruptionReason()).isNull();
    }
}
