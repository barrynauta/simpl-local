package eu.europa.ec.simpl.offboarding.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.Enums.CheckType;
import eu.europa.ec.simpl.offboarding.domain.Enums.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.Enums.Outcome;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.service.Stores;
import eu.europa.ec.simpl.offboarding.service.Stores.EndEntry;
import eu.europa.ec.simpl.offboarding.service.Stores.EndWrite;
import eu.europa.ec.simpl.offboarding.service.Stores.HeldEmail;
import eu.europa.ec.simpl.offboarding.service.Stores.StartEntry;
import eu.europa.ec.simpl.offboarding.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;

class StoreIntegrationTest extends IntegrationTest {
    @Autowired
    Stores.Attempts attempts;

    @Autowired
    Stores.Locks locks;

    @Autowired
    Stores.ForcedRequests requests;

    @Autowired
    Stores.Outbox outbox;

    @Autowired
    Stores.Retention retention;

    static final List<CheckOutcome> CHECKS = List.of(
            CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE),
            CheckOutcome.counted(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, 2));

    static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    static StartEntry start(UUID pid, Instant at, ForcedRequestSummary forced) {
        return new StartEntry(
                UUID.randomUUID(), pid, "op", at, "a reason long enough to pass", CHECKS, true, forced, "corr");
    }

    static EndEntry end(StartEntry s, Result result, Instant at) {
        return new EndEntry(
                s.id(),
                s.participantId(),
                result,
                at,
                ParticipantStatus.OFFBOARDED,
                1,
                0,
                1,
                List.of("u1"),
                0,
                false,
                null);
    }

    @Test
    void attemptsRoundTrip() {
        UUID pid = UUID.randomUUID();
        Instant at = now();
        StartEntry stopped = start(pid, at.minusSeconds(60), null);
        attempts.writeStopped(
                stopped,
                new EndEntry(
                        stopped.id(),
                        pid,
                        Result.STOPPED,
                        at.minusSeconds(59),
                        ParticipantStatus.ACTIVE,
                        0,
                        0,
                        0,
                        List.of(),
                        0,
                        false,
                        null));
        OffboardingRecord stoppedRecord = attempts.find(pid, stopped.id()).orElseThrow();
        assertThat(stoppedRecord.result()).isEqualTo(Result.STOPPED);
        assertThat(stoppedRecord.checks()).isEqualTo(CHECKS);
        assertThat(stoppedRecord.requestedAt()).isEqualTo(stopped.requestedAt());
        assertThat(stoppedRecord.notification()).isEqualTo(NotificationState.NOT_APPLICABLE);
        assertThat(attempts.changeFlowStartedBefore(pid)).isTrue();

        ForcedRequestSummary forced = new ForcedRequestSummary(UUID.randomUUID(), "a", "b", "why");
        StartEntry s = start(pid, at, forced);
        attempts.writeStart(s, new HeldEmail("rep@example.org", "Org\nName"));
        assertThat(attempts.notification(s.id())).isEqualTo(NotificationState.NOT_APPLICABLE);
        assertThat(attempts.openAttempts(Instant.now().plusSeconds(1), 1000)).anySatisfy(o -> {
            assertThat(o.start().id()).isEqualTo(s.id());
            assertThat(o.email().organization()).isEqualTo("Org Name");
            assertThat(o.start().forced()).isEqualTo(forced);
        });
        attempts.markRecoveryTry(s.id(), Instant.now());
        attempts.markRecoveryTry(s.id(), Instant.now().plusSeconds(5));
        assertThat(attempts.openAttempts(Instant.now(), 1000))
                .noneMatch(o -> o.start().id().equals(s.id()));

        EndWrite write =
                attempts.writeEnd(end(s, Result.FORCED, at.plusSeconds(1)), new EmailRenderer.Email("subj", "body"));
        assertThat(write).isEqualTo(EndWrite.WRITTEN);
        assertThat(attempts.notification(s.id())).isEqualTo(NotificationState.QUEUED);
        OffboardingRecord latest = attempts.latestEnded(pid).orElseThrow();
        assertThat(latest.id()).isEqualTo(s.id());
        assertThat(latest.forcedRequest()).isEqualTo(forced);
        assertThat(latest.disabledUserIds()).containsExactly("u1");

        StartEntry second = start(pid, at.plusSeconds(2), null);
        attempts.writeStart(second, null);
        assertThat(attempts.writeEnd(end(second, Result.COMPLETED, at.plusSeconds(3)), null))
                .isEqualTo(EndWrite.ANOTHER_ATTEMPT_COMPLETED);
        EndEntry interrupted = new EndEntry(
                second.id(),
                pid,
                Result.INTERRUPTED,
                at.plusSeconds(3),
                ParticipantStatus.OFFBOARDED,
                0,
                0,
                0,
                List.of(),
                0,
                true,
                OffboardingRecord.ANOTHER_ATTEMPT_COMPLETED);
        assertThat(attempts.writeEnd(interrupted, null)).isEqualTo(EndWrite.WRITTEN);
        assertThat(attempts.notification(second.id())).isEqualTo(NotificationState.NOT_APPLICABLE);
        assertThatThrownBy(() -> attempts.writeEnd(interrupted, null)).isInstanceOf(DuplicateKeyException.class);
        assertThat(attempts.find(pid, second.id()).orElseThrow().recovered()).isTrue();
        attempts.ping();

        UUID other = UUID.randomUUID();
        StartEntry voided = start(other, at, null);
        attempts.writeStart(voided, new HeldEmail(null, null));
        attempts.writeEnd(
                new EndEntry(
                        voided.id(),
                        other,
                        Result.VOID,
                        at,
                        ParticipantStatus.ACTIVE,
                        0,
                        0,
                        0,
                        List.of(),
                        0,
                        false,
                        null),
                null);
        assertThat(attempts.find(other, voided.id())).isEmpty();
        assertThat(attempts.latestEnded(other)).isEmpty();
        assertThat(attempts.changeFlowStartedBefore(other)).isFalse();
        assertThat(attempts.notification(UUID.randomUUID())).isEqualTo(NotificationState.NOT_APPLICABLE);
    }

    @Test
    void outboxAndRetention() {
        UUID pid = UUID.randomUUID();
        Instant old = now().minus(Duration.ofDays(4000));
        StartEntry s = start(pid, old, null);
        attempts.writeStart(s, new HeldEmail("rep@example.org", "Org"));
        attempts.writeEnd(end(s, Result.COMPLETED, old), new EmailRenderer.Email("subj", "body"));
        assertThat(outbox.queued(Instant.now().plusSeconds(1), 1000)).anySatisfy(e -> {
            assertThat(e.attemptId()).isEqualTo(s.id());
            assertThat(e.recipient()).isEqualTo("rep@example.org");
            assertThat(e.subject()).isEqualTo("subj");
        });
        outbox.markFailed(s.id(), Instant.now());
        assertThat(outbox.queued(Instant.now().minusSeconds(60), 1000))
                .noneMatch(e -> e.attemptId().equals(s.id()));
        outbox.markSent(s.id(), Instant.now());
        assertThat(attempts.notification(s.id())).isEqualTo(NotificationState.SENT);
        assertThat(retention.purge(now().minus(Duration.ofDays(3650)))).isGreaterThanOrEqualTo(1);
        assertThat(attempts.find(pid, s.id())).isEmpty();
    }

    @Test
    void locks() {
        UUID pid = UUID.randomUUID();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        assertThat(locks.isHeld(pid)).isFalse();
        assertThat(locks.tryAcquire(pid, a, Duration.ofSeconds(60))).isTrue();
        assertThat(locks.isHeld(pid)).isTrue();
        assertThat(locks.tryAcquire(pid, b, Duration.ofSeconds(60))).isFalse();
        locks.release(pid, b);
        assertThat(locks.isHeld(pid)).isTrue();
        locks.release(pid, a);
        assertThat(locks.tryAcquire(pid, b, Duration.ZERO)).isTrue();
        assertThat(locks.tryAcquire(pid, a, Duration.ofSeconds(60))).isTrue();
    }

    @Test
    void forcedRequests() {
        UUID pid = UUID.randomUUID();
        Instant at = now();
        ForcedRequest first = request(pid, at, at.plusSeconds(3600));
        assertThat(requests.insert(first, at)).isTrue();
        assertThat(requests.pendingExists(pid, at)).isTrue();
        assertThat(requests.insert(request(pid, at, at.plusSeconds(3600)), at)).isFalse();
        assertThat(requests.find(pid, first.id())).contains(first);
        assertThat(requests.find(UUID.randomUUID(), first.id())).isEmpty();
        assertThat(requests.cancel(first.id(), "op-b", at.plusSeconds(4000))).isFalse();
        assertThat(requests.cancel(first.id(), "op-b", at)).isTrue();
        assertThat(requests.find(pid, first.id()).orElseThrow().cancelledBy()).isEqualTo("op-b");

        ForcedRequest second = request(pid, at.plusSeconds(1), at.plusSeconds(10));
        assertThat(requests.insert(second, at)).isTrue();
        // a pending request past its expiry is set to EXPIRED when a new one is made
        ForcedRequest third = request(pid, at.plusSeconds(20), at.plusSeconds(3600));
        assertThat(requests.insert(third, at.plusSeconds(20))).isTrue();
        assertThat(requests.find(pid, second.id()).orElseThrow().state()).isEqualTo(RequestState.EXPIRED);
        UUID attempt = UUID.randomUUID();
        assertThat(requests.confirm(third.id(), "op-c", attempt, at.plusSeconds(21)))
                .isTrue();
        assertThat(requests.confirm(third.id(), "op-c", attempt, at.plusSeconds(21)))
                .isFalse();
        ForcedRequest confirmed = requests.find(pid, third.id()).orElseThrow();
        assertThat(confirmed.offboardingId()).isEqualTo(attempt);
        assertThat(confirmed.confirmedBy()).isEqualTo("op-c");
        assertThat(requests.list(pid, 100))
                .extracting(ForcedRequest::id)
                .containsExactly(third.id(), second.id(), first.id());
        assertThat(requests.list(pid, 1)).hasSize(1);

        UUID other = UUID.randomUUID();
        ForcedRequest due = request(other, at, at.plusSeconds(5));
        requests.insert(due, at);
        assertThat(requests.expireDue(at.plusSeconds(6))).isGreaterThanOrEqualTo(1);
        assertThat(requests.pendingExists(other, at)).isFalse();
    }

    static ForcedRequest request(UUID pid, Instant at, Instant expires) {
        return new ForcedRequest(
                UUID.randomUUID(),
                pid,
                RequestState.PENDING,
                "a reason long enough to pass",
                UUID.randomUUID(),
                "op-a",
                at,
                expires,
                null,
                null,
                null);
    }
}
