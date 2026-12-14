package eu.europa.ec.simpl.offboarding.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Store integration test against a real PostgreSQL 16 via Testcontainers (E108). */
@Testcontainers
class JdbcOffboardingStoreIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static JdbcOffboardingStore store;
    static JdbcTemplate jdbc;

    @BeforeAll
    static void setUp() throws Exception {
        DataSource dataSource =
                new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbc = new JdbcTemplate(dataSource);

        jdbc.execute("CREATE ROLE offboarding");
        jdbc.execute("CREATE ROLE offboarding_retention");

        SpringLiquibase liquibase = new SpringLiquibase();
        liquibase.setDataSource(dataSource);
        liquibase.setChangeLog("classpath:db/changelog/db.changelog-master.xml");
        liquibase.afterPropertiesSet();

        store = new JdbcOffboardingStore(jdbc, new ObjectMapper());
    }

    private static UUID id(int n) {
        return new UUID(0, n);
    }

    @Test
    void writesAndReadsAStartEntry() {
        UUID attemptId = id(1);
        UUID participantId = id(2);
        AttemptStartRow row = new AttemptStartRow(
                attemptId,
                participantId,
                "operator-1",
                Instant.parse("2026-12-11T10:00:00Z"),
                "reason",
                List.of(new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.PASSED, null)),
                new ForcedRequestSummary(UUID.randomUUID(), "operator-1", null, "reason"));

        store.insertStart(row);
        AttemptStartRow read = store.findStart(attemptId).orElseThrow();

        assertThat(read.attemptId()).isEqualTo(attemptId);
        assertThat(read.participantId()).isEqualTo(participantId);
        assertThat(read.requestedBy()).isEqualTo("operator-1");
        assertThat(read.reason()).isEqualTo("reason");
        assertThat(read.checks()).hasSize(1);
        assertThat(read.checks().get(0).check()).isEqualTo(Check.ACTIVE_CONTRACTS);
        assertThat(read.checks().get(0).outcome()).isEqualTo(CheckOutcome.PASSED);
        assertThat(read.forcedRequest()).isNotNull();
    }

    @Test
    void writesAndReadsAnEndEntry() {
        UUID attemptId = id(3);
        UUID participantId = id(4);
        AttemptEndRow row = new AttemptEndRow(
                attemptId,
                participantId,
                OffboardingResult.COMPLETED,
                ParticipantStatus.OFFBOARDED,
                Instant.parse("2026-12-11T10:01:00Z"),
                2,
                0,
                1,
                List.of(UUID.randomUUID()),
                0,
                false,
                null,
                false);

        store.insertEnd(row);
        AttemptEndRow read = store.findEnd(attemptId).orElseThrow();

        assertThat(read.result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(read.participantStatus()).isEqualTo(ParticipantStatus.OFFBOARDED);
        assertThat(read.revokedCredentials()).isEqualTo(2);
        assertThat(read.disabledAccounts()).isEqualTo(1);
        assertThat(read.disabledUserIds()).hasSize(1);
    }

    @Test
    void openStartsExcludeFinishedAttempts() {
        UUID open = id(5);
        UUID closed = id(6);
        UUID participantId = id(7);
        Instant at = Instant.parse("2026-12-11T10:00:00Z");
        store.insertStart(new AttemptStartRow(open, participantId, "op", at, "r", List.of(), null));
        store.insertStart(new AttemptStartRow(closed, participantId, "op", at.plusSeconds(1), "r", List.of(), null));
        store.insertEnd(new AttemptEndRow(
                closed,
                participantId,
                OffboardingResult.STOPPED,
                ParticipantStatus.ACTIVE,
                at.plusSeconds(2),
                0,
                0,
                0,
                List.of(),
                0,
                false,
                null,
                false));

        List<AttemptStartRow> openStarts = store.findOpenStarts(0, 10);
        assertThat(openStarts).extracting(AttemptStartRow::attemptId).containsExactly(open);
    }

    @Test
    void detectsCompletedAndPassedAttempts() {
        UUID participantId = id(8);
        store.insertEnd(new AttemptEndRow(
                id(9),
                participantId,
                OffboardingResult.COMPLETED,
                ParticipantStatus.OFFBOARDED,
                Instant.now(),
                0,
                0,
                0,
                List.of(),
                0,
                false,
                null,
                false));

        assertThat(store.hasCompletedOrForcedEnd(participantId)).isTrue();
        assertThat(store.hasPassedAttempt(participantId)).isTrue();
    }

    @Test
    void managesTheForcedRequestLifecycle() {
        UUID participantId = id(10);
        UUID requestId = id(11);
        ForcedRequestRow row = new ForcedRequestRow(
                requestId,
                participantId,
                ForcedRequestState.PENDING,
                "reason",
                id(12),
                "operator-1",
                Instant.parse("2026-12-11T10:00:00Z"),
                Instant.parse("2026-12-16T10:00:00Z"),
                null,
                null,
                null);

        store.insertForcedRequest(row);
        assertThat(store.findPendingForcedRequest(participantId)).isPresent();

        store.markForcedRequestConfirmed(requestId, "operator-2", id(13));
        assertThat(store.findForcedRequest(requestId).orElseThrow().state()).isEqualTo(ForcedRequestState.CONFIRMED);
        assertThat(store.hasConfirmedForcedRequest(participantId)).isTrue();
    }

    @Test
    void expiresPendingRequestsPastTheirExpiry() {
        UUID participantId = id(14);
        UUID expiredId = id(15);
        UUID futureId = id(16);
        store.insertForcedRequest(new ForcedRequestRow(
                expiredId,
                participantId,
                ForcedRequestState.PENDING,
                "r",
                null,
                "op",
                Instant.parse("2026-12-11T10:00:00Z"),
                Instant.parse("2026-12-11T10:00:00Z"),
                null,
                null,
                null));
        store.insertForcedRequest(new ForcedRequestRow(
                futureId,
                participantId,
                ForcedRequestState.PENDING,
                "r",
                null,
                "op",
                Instant.parse("2026-12-11T10:00:00Z"),
                Instant.parse("2026-12-20T10:00:00Z"),
                null,
                null,
                null));

        List<UUID> expired = store.expireForcedRequests(Instant.parse("2026-12-12T10:00:00Z"));
        assertThat(expired).containsExactly(expiredId);
        assertThat(store.findForcedRequest(futureId).orElseThrow().state()).isEqualTo(ForcedRequestState.PENDING);
    }

    @Test
    void releasesOutboxEntriesForRelay() {
        UUID attemptId = id(17);
        UUID participantId = id(18);
        store.insertOutbox(new OutboxRow(attemptId, participantId, "HELD", "to@example", null, null, null));

        store.releaseOutbox(attemptId, "subject", "body");
        assertThat(store.findOutbox(attemptId).orElseThrow().state()).isEqualTo("QUEUED");
        assertThat(store.findQueuedOutbox(0, 10)).hasSize(1);

        store.markOutboxSent(attemptId);
        assertThat(store.findOutbox(attemptId).orElseThrow().state()).isEqualTo("SENT");
        assertThat(store.findQueuedOutbox(0, 10)).isEmpty();
    }

    @Test
    void acquiresReleasesAndDetectsTheParticipantLock() {
        UUID participantId = id(19);
        Instant now = Instant.parse("2026-12-11T10:00:00Z");
        Instant lockUntil = Instant.parse("2026-12-11T10:02:00Z");

        assertThat(store.acquireLock(participantId, "owner", lockUntil, now)).isTrue();
        assertThat(store.isLockHeld(participantId, now)).isTrue();
        // A second owner cannot take an unexpired lock.
        assertThat(store.acquireLock(participantId, "other", lockUntil, now)).isFalse();

        store.releaseLock(participantId, "owner");
        assertThat(store.isLockHeld(participantId, now)).isFalse();
    }

    @Test
    void takesOverAnExpiredLock() {
        UUID participantId = id(20);
        Instant now = Instant.parse("2026-12-11T10:00:00Z");
        assertThat(store.acquireLock(participantId, "owner", now.minusSeconds(60), now))
                .isTrue();
        assertThat(store.acquireLock(participantId, "other", now.plusSeconds(120), now))
                .isTrue();
        assertThat(store.isLockHeld(participantId, now)).isTrue();
    }
}
