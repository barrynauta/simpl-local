package eu.europa.ec.simpl.offboarding.store;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestSummary;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AttemptStartRowTest {

    @Test
    void exposesAllComponents() {
        UUID attemptId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        Instant requestedAt = Instant.parse("2026-01-01T10:00:00Z");
        List<CheckResult> checks = List.of(new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.PASSED, null));
        ForcedRequestSummary forced = new ForcedRequestSummary(UUID.randomUUID(), "requester", "confirmer", "reason");

        AttemptStartRow row =
                new AttemptStartRow(attemptId, participantId, "operator", requestedAt, "reason", checks, forced);

        assertThat(row.attemptId()).isEqualTo(attemptId);
        assertThat(row.participantId()).isEqualTo(participantId);
        assertThat(row.requestedBy()).isEqualTo("operator");
        assertThat(row.requestedAt()).isEqualTo(requestedAt);
        assertThat(row.reason()).isEqualTo("reason");
        assertThat(row.checks()).isEqualTo(checks);
        assertThat(row.forcedRequest()).isEqualTo(forced);
    }

    @Test
    void forcedRequestMayBeNull() {
        AttemptStartRow row = new AttemptStartRow(
                UUID.randomUUID(), UUID.randomUUID(), "operator", Instant.now(), "reason", List.of(), null);
        assertThat(row.forcedRequest()).isNull();
    }
}
