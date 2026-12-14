package eu.europa.ec.simpl.offboarding.dto;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OffboardingResponseTest {

    @Test
    void exposesAllComponents() {
        UUID id = UUID.randomUUID();
        ParticipantStateResponse participant =
                new ParticipantStateResponse(UUID.randomUUID(), ParticipantStatus.OFFBOARDED);
        Instant requestedAt = Instant.parse("2026-01-01T10:00:00Z");
        Instant finishedAt = Instant.parse("2026-01-01T10:05:00Z");
        List<CheckOutcomeResponse> checks =
                List.of(new CheckOutcomeResponse(Check.ACTIVE_CONTRACTS, CheckOutcome.PASSED, null));
        UUID disabled = UUID.randomUUID();
        List<UUID> disabledUserIds = List.of(disabled);
        ForcedRequestSummaryResponse forced =
                new ForcedRequestSummaryResponse(UUID.randomUUID(), "requester", "confirmer", "reason");

        OffboardingResponse response = new OffboardingResponse(
                id,
                participant,
                "operator",
                requestedAt,
                finishedAt,
                "reason",
                OffboardingResult.FORCED,
                checks,
                2,
                0,
                1,
                disabledUserIds,
                0,
                NotificationState.SENT,
                true,
                forced,
                "none");

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.participant()).isEqualTo(participant);
        assertThat(response.requestedBy()).isEqualTo("operator");
        assertThat(response.requestedAt()).isEqualTo(requestedAt);
        assertThat(response.finishedAt()).isEqualTo(finishedAt);
        assertThat(response.reason()).isEqualTo("reason");
        assertThat(response.result()).isEqualTo(OffboardingResult.FORCED);
        assertThat(response.checks()).isEqualTo(checks);
        assertThat(response.revokedCredentials()).isEqualTo(2);
        assertThat(response.failedRevocations()).isZero();
        assertThat(response.disabledAccounts()).isEqualTo(1);
        assertThat(response.disabledUserIds()).isEqualTo(disabledUserIds);
        assertThat(response.failedAccounts()).isZero();
        assertThat(response.notification()).isEqualTo(NotificationState.SENT);
        assertThat(response.recovered()).isTrue();
        assertThat(response.forcedRequest()).isEqualTo(forced);
        assertThat(response.interruptionReason()).isEqualTo("none");
    }

    @Test
    void optionalMembersMayBeNull() {
        OffboardingResponse response = new OffboardingResponse(
                UUID.randomUUID(),
                new ParticipantStateResponse(UUID.randomUUID(), ParticipantStatus.ACTIVE),
                "operator",
                Instant.now(),
                null,
                "reason",
                OffboardingResult.COMPLETED,
                List.of(),
                0,
                0,
                0,
                List.of(),
                0,
                NotificationState.NOT_APPLICABLE,
                null,
                null,
                null);
        assertThat(response.finishedAt()).isNull();
        assertThat(response.recovered()).isNull();
        assertThat(response.forcedRequest()).isNull();
        assertThat(response.interruptionReason()).isNull();
    }
}
