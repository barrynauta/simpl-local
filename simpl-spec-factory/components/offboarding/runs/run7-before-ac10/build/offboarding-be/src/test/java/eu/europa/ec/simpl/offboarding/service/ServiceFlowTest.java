package eu.europa.ec.simpl.offboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Enums.CheckType;
import eu.europa.ec.simpl.offboarding.domain.Enums.Outcome;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.ExpiryCalculator;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.OffboardingException;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.service.NeighbourException.Kind;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessResourceFailureException;

class ServiceFlowTest {
    static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    final ParticipantReader reader = mock(ParticipantReader.class);
    final Stores.Attempts attempts = mock(Stores.Attempts.class);
    final Stores.Locks locks = mock(Stores.Locks.class);
    final Stores.ForcedRequests requests = mock(Stores.ForcedRequests.class);
    final CheckRunner checks = mock(CheckRunner.class);
    final ChangeRunner changes = mock(ChangeRunner.class);
    final AttemptRecorder recorder = mock(AttemptRecorder.class);
    final DomainClock clock = new DomainClock(Clock.fixed(NOW, ZoneOffset.UTC), true);
    final OffboardingService service = new OffboardingService(
            reader, attempts, locks, checks, changes, recorder, clock, Duration.ofSeconds(10), Duration.ofSeconds(60));
    final ForcedRequestService forced = new ForcedRequestService(
            reader,
            attempts,
            locks,
            requests,
            service,
            checks,
            changes,
            recorder,
            new ExpiryCalculator(ZoneId.of("UTC"), 3, null),
            clock,
            Duration.ofSeconds(10));
    final Operator a = new Operator("op-a", null);
    final Operator b = new Operator("op-b", null);
    final OffboardingRecord done = mock(OffboardingRecord.class);

    static final CheckOutcome NP = CheckOutcome.of(CheckType.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE);
    static final CheckOutcome NA = CheckOutcome.of(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_APPLICABLE);
    static final CheckOutcome FAILED = CheckOutcome.counted(CheckType.ACTIVE_CONTRACTS, 1);

    static ParticipantInfo participant(ParticipantStatus status, boolean authority) {
        return new ParticipantInfo(UUID.randomUUID(), "Org", null, authority, status, List.of(), List.of());
    }

    static void assertProblem(ThrowingCallable call, ProblemType type) {
        assertThatThrownBy(call)
                .isInstanceOf(OffboardingException.class)
                .extracting(e -> ((OffboardingException) e).type())
                .isEqualTo(type);
    }

    ParticipantInfo read(ParticipantInfo p) {
        when(reader.read(eq(p.id()), any())).thenReturn(p);
        return p;
    }

    @Test
    void offboardRunsChecksThenChanges() {
        ParticipantInfo p = read(participant(ParticipantStatus.ACTIVE, false));
        when(locks.tryAcquire(eq(p.id()), any(), any())).thenReturn(true);
        when(checks.run(eq(p), eq(a), any())).thenReturn(List.of(NA, NA));
        when(changes.run(any(), eq(a), any())).thenReturn(done);
        assertThat(service.offboard(p.id(), "reason", a, "corr")).isSameAs(done);
        verify(locks).release(eq(p.id()), any());

        when(checks.run(eq(p), eq(a), any())).thenReturn(List.of(NP, NA));
        when(recorder.stopped(any())).thenReturn(done);
        assertThat(service.offboard(p.id(), "reason", a, "corr")).isSameAs(done);
        verify(recorder).stopped(any());
    }

    @Test
    void repeatedOffboardSkipsTheChecks() {
        ParticipantInfo p = read(participant(ParticipantStatus.OFFBOARDING, false));
        when(locks.tryAcquire(eq(p.id()), any(), any())).thenReturn(true);
        when(attempts.changeFlowStartedBefore(p.id())).thenReturn(true);
        doThrow(new IllegalStateException("x")).when(locks).release(any(), any());
        when(changes.run(any(), eq(a), any())).thenReturn(done);
        assertThat(service.offboard(p.id(), "reason", a, null)).isSameAs(done);
        verify(checks, never()).run(any(), any(), any());

        when(attempts.changeFlowStartedBefore(p.id())).thenReturn(false);
        when(checks.run(any(), any(), any())).thenReturn(List.of(NA, NA));
        service.offboard(p.id(), "reason", a, null);
        verify(checks).run(any(), any(), any());
    }

    @Test
    void offboardRefusals() {
        ParticipantInfo authority = read(participant(ParticipantStatus.ACTIVE, true));
        assertProblem(() -> service.offboard(authority.id(), "r", a, null), ProblemType.INVALID_STATE);
        ParticipantInfo gone = read(participant(ParticipantStatus.OFFBOARDED, false));
        assertProblem(() -> service.offboard(gone.id(), "r", a, null), ProblemType.INVALID_STATE);
        ParticipantInfo p = read(participant(ParticipantStatus.ACTIVE, false));
        when(locks.tryAcquire(eq(p.id()), any(), any())).thenReturn(false);
        assertProblem(() -> service.offboard(p.id(), "r", a, null), ProblemType.RESOURCE_IN_USE);
        when(locks.tryAcquire(eq(p.id()), any(), any())).thenThrow(new DataAccessResourceFailureException("down"));
        assertProblem(() -> service.offboard(p.id(), "r", a, null), ProblemType.DEPENDENCY_UNAVAILABLE);
        ParticipantInfo q = read(participant(ParticipantStatus.ACTIVE, false));
        when(locks.tryAcquire(eq(q.id()), any(), any())).thenReturn(true);
        when(checks.run(any(), any(), any())).thenReturn(List.of(NA, NA));
        when(changes.run(any(), any(), any())).thenThrow(new StoreUnavailableException("lost", null));
        assertProblem(() -> service.offboard(q.id(), "r", a, null), ProblemType.DEPENDENCY_UNAVAILABLE);
        UUID pid = UUID.randomUUID();
        when(attempts.find(eq(pid), any())).thenReturn(Optional.empty());
        assertProblem(() -> service.get(pid, UUID.randomUUID()), ProblemType.RESOURCE_NOT_FOUND);
        UUID id = UUID.randomUUID();
        when(attempts.find(pid, id)).thenReturn(Optional.of(done));
        assertThat(service.get(pid, id)).isSameAs(done);
    }

    OffboardingRecord stopped(List<CheckOutcome> checkOutcomes, Result result) {
        return new OffboardingRecord(
                UUID.randomUUID(),
                null,
                "op-a",
                NOW,
                NOW,
                "r",
                result,
                checkOutcomes,
                0,
                0,
                0,
                List.of(),
                0,
                null,
                null,
                null,
                null);
    }

    @Test
    void createForcedRequest() {
        ParticipantInfo p = read(participant(ParticipantStatus.ACTIVE, false));
        OffboardingRecord base = stopped(List.of(NP, NA), Result.STOPPED);
        when(attempts.latestEnded(p.id())).thenReturn(Optional.of(base));
        when(requests.insert(any(), eq(NOW))).thenReturn(true);
        ForcedRequest r = forced.create(p.id(), "reason", a);
        assertThat(r.state()).isEqualTo(RequestState.PENDING);
        assertThat(r.basedOnOffboardingId()).isEqualTo(base.id());
        assertThat(r.requestedBy()).isEqualTo("op-a");
        assertThat(r.expiresAt()).isEqualTo(Instant.parse("2026-06-04T10:00:00Z"));
        when(requests.insert(any(), eq(NOW))).thenReturn(false);
        assertProblem(() -> forced.create(p.id(), "reason", a), ProblemType.RESOURCE_IN_USE);

        when(locks.isHeld(p.id())).thenReturn(true);
        assertProblem(() -> forced.create(p.id(), "reason", a), ProblemType.RESOURCE_IN_USE);
        when(locks.isHeld(p.id())).thenReturn(false);
        when(requests.pendingExists(p.id(), NOW)).thenReturn(true);
        assertProblem(() -> forced.create(p.id(), "reason", a), ProblemType.RESOURCE_IN_USE);
        when(requests.pendingExists(p.id(), NOW)).thenReturn(false);

        when(attempts.latestEnded(p.id())).thenReturn(Optional.of(stopped(List.of(NP, FAILED), Result.STOPPED)));
        assertProblem(() -> forced.create(p.id(), "reason", a), ProblemType.INVALID_STATE);
        when(attempts.latestEnded(p.id())).thenReturn(Optional.of(stopped(List.of(NP, NA), Result.INTERRUPTED)));
        assertProblem(() -> forced.create(p.id(), "reason", a), ProblemType.INVALID_STATE);
        when(attempts.latestEnded(p.id())).thenReturn(Optional.empty());
        assertProblem(() -> forced.create(p.id(), "reason", a), ProblemType.INVALID_STATE);
        ParticipantInfo offboarding = read(participant(ParticipantStatus.OFFBOARDING, false));
        assertProblem(() -> forced.create(offboarding.id(), "reason", a), ProblemType.INVALID_STATE);
    }

    ForcedRequest request(UUID pid, Instant expires, RequestState state) {
        return new ForcedRequest(
                UUID.randomUUID(),
                pid,
                state,
                "reason",
                UUID.randomUUID(),
                "op-a",
                NOW.minusSeconds(10),
                expires,
                null,
                null,
                null);
    }

    @Test
    void listAndCancel() {
        ParticipantInfo p = read(participant(ParticipantStatus.ACTIVE, false));
        ForcedRequest pending = request(p.id(), NOW.plusSeconds(60), RequestState.PENDING);
        ForcedRequest lapsed = request(p.id(), NOW, RequestState.PENDING);
        when(requests.list(p.id(), 100)).thenReturn(List.of(pending, lapsed));
        assertThat(forced.list(p.id(), Set.of()))
                .extracting(ForcedRequest::state)
                .containsExactly(RequestState.PENDING, RequestState.EXPIRED);
        assertThat(forced.list(p.id(), Set.of(RequestState.EXPIRED))).hasSize(1);

        when(requests.find(p.id(), pending.id())).thenReturn(Optional.of(pending));
        when(requests.cancel(pending.id(), "op-b", NOW)).thenReturn(true);
        assertThat(forced.cancel(p.id(), pending.id(), b)).isSameAs(pending);
        when(requests.cancel(pending.id(), "op-b", NOW)).thenReturn(false);
        assertProblem(() -> forced.cancel(p.id(), pending.id(), b), ProblemType.INVALID_STATE);
        when(requests.find(p.id(), lapsed.id())).thenReturn(Optional.of(lapsed));
        assertProblem(() -> forced.cancel(p.id(), lapsed.id(), b), ProblemType.INVALID_STATE);
        assertProblem(() -> forced.cancel(p.id(), UUID.randomUUID(), b), ProblemType.RESOURCE_NOT_FOUND);
        when(requests.find(any(), any())).thenThrow(new DataAccessResourceFailureException("down"));
        assertProblem(() -> forced.cancel(p.id(), UUID.randomUUID(), b), ProblemType.DEPENDENCY_UNAVAILABLE);
    }

    @Test
    void confirm() {
        ParticipantInfo p = read(participant(ParticipantStatus.ACTIVE, false));
        when(locks.tryAcquire(eq(p.id()), any(), any())).thenReturn(true);
        ForcedRequest pending = request(p.id(), NOW.plusSeconds(60), RequestState.PENDING);
        when(requests.find(p.id(), pending.id())).thenReturn(Optional.of(pending));
        assertProblem(() -> forced.confirm(p.id(), pending.id(), a, "c"), ProblemType.SAME_OPERATOR);

        when(checks.run(any(), any(), any())).thenReturn(List.of(NP, NA));
        when(requests.confirm(eq(pending.id()), eq("op-b"), any(), eq(NOW))).thenReturn(false);
        assertProblem(() -> forced.confirm(p.id(), pending.id(), b, "c"), ProblemType.INVALID_STATE);

        when(requests.confirm(eq(pending.id()), eq("op-b"), any(), eq(NOW))).thenReturn(true);
        when(changes.run(any(), eq(b), any())).thenReturn(done);
        assertThat(forced.confirm(p.id(), pending.id(), b, "c")).isSameAs(done);
        verify(changes)
                .run(
                        org.mockito.ArgumentMatchers.argThat(at -> at.forced() != null
                                && at.forced().confirmedBy().equals("op-b")
                                && at.forced().requestedBy().equals("op-a")),
                        eq(b),
                        any());

        when(checks.run(any(), any(), any())).thenReturn(List.of(FAILED, NA));
        when(recorder.stopped(any())).thenReturn(done);
        assertThat(forced.confirm(p.id(), pending.id(), b, "c")).isSameAs(done);
        verify(recorder).stopped(any());

        ForcedRequest lapsed = request(p.id(), NOW, RequestState.PENDING);
        when(requests.find(p.id(), lapsed.id())).thenReturn(Optional.of(lapsed));
        assertProblem(() -> forced.confirm(p.id(), lapsed.id(), b, "c"), ProblemType.INVALID_STATE);
    }

    @Test
    void participantReader() {
        Ports.IdentityProvider idp = mock(Ports.IdentityProvider.class);
        ParticipantReader real = new ParticipantReader(idp, new Retrier(List.of()));
        ParticipantInfo p = participant(ParticipantStatus.ACTIVE, false);
        when(idp.getParticipant(eq(p.id()), any())).thenReturn(Optional.of(p));
        assertThat(real.read(p.id(), Deadline.none())).isSameAs(p);
        UUID missing = UUID.randomUUID();
        when(idp.getParticipant(eq(missing), any())).thenReturn(Optional.empty());
        assertProblem(() -> real.read(missing, Deadline.none()), ProblemType.RESOURCE_NOT_FOUND);
        UUID down = UUID.randomUUID();
        when(idp.getParticipant(eq(down), any())).thenThrow(new NeighbourException(Kind.TRANSIENT, 503, "down"));
        assertProblem(() -> real.read(down, Deadline.none()), ProblemType.DEPENDENCY_UNAVAILABLE);
        ParticipantReader.requireActive(p);
        assertProblem(
                () -> ParticipantReader.requireActive(participant(ParticipantStatus.OFFBOARDING, false)),
                ProblemType.INVALID_STATE);
        assertProblem(
                () -> ParticipantReader.requireActive(participant(ParticipantStatus.ACTIVE, true)),
                ProblemType.INVALID_STATE);
    }

    @Test
    void domainClockTruncatesToMicroseconds() {
        // REG-001
        Instant nanos = Instant.parse("2026-06-01T10:00:00.123456789Z");
        DomainClock fixed = new DomainClock(Clock.fixed(nanos, ZoneOffset.UTC), true);
        assertThat(fixed.now()).isEqualTo(Instant.parse("2026-06-01T10:00:00.123456Z"));
        assertThat(fixed.testClockEnabled()).isTrue();
        fixed.set(Instant.parse("2030-01-01T00:00:00.999999999Z"));
        assertThat(fixed.now()).isEqualTo(Instant.parse("2030-01-01T00:00:00.999999Z"));
        fixed.reset();
        assertThat(fixed.now()).isEqualTo(Instant.parse("2026-06-01T10:00:00.123456Z"));
        DomainClock off = new DomainClock(Clock.systemUTC(), false);
        assertThat(off.testClockEnabled()).isFalse();
        assertThat(off.now().getNano() % 1000).isZero();
        assertThatThrownBy(() -> off.set(NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void retrier() {
        List<Duration> slept = new java.util.ArrayList<>();
        Retrier retrier = new Retrier(List.of(Duration.ofMillis(1), Duration.ofMillis(2))) {
            @Override
            protected void sleep(Duration wait) {
                slept.add(wait);
            }
        };
        assertThat(retrier.waits()).hasSize(2);
        int[] calls = {0};
        Supplier<String> twiceTransient = () -> {
            if (calls[0]++ < 2) {
                throw NeighbourException.forStatus(503, "x");
            }
            return "ok";
        };
        assertThat(retrier.call(twiceTransient, Deadline.none())).isEqualTo("ok");
        assertThat(slept).containsExactly(Duration.ofMillis(1), Duration.ofMillis(2));
        calls[0] = -5;
        assertThatThrownBy(() -> retrier.call(twiceTransient, Deadline.none())).isInstanceOf(NeighbourException.class);
        calls[0] = 0;
        assertThatThrownBy(() -> retrier.call(twiceTransient, Deadline.in(Duration.ofNanos(1))))
                .isInstanceOf(NeighbourException.class);
        int[] runs = {0};
        assertThatThrownBy(() -> retrier.run(
                        () -> {
                            runs[0]++;
                            throw NeighbourException.forStatus(400, "x");
                        },
                        Deadline.none()))
                .isInstanceOf(NeighbourException.class);
        assertThat(runs[0]).isEqualTo(1);
        retrier.run(() -> runs[0]++, Deadline.none());
        assertThat(runs[0]).isEqualTo(2);

        Retrier real = new Retrier(List.of(Duration.ofMillis(1)));
        calls[0] = 1;
        assertThat(real.call(twiceTransient, Deadline.none())).isEqualTo("ok");
        Thread.currentThread().interrupt();
        assertThatThrownBy(() -> real.sleep(Duration.ofSeconds(1))).isInstanceOf(NeighbourException.class);
        assertThat(Thread.interrupted()).isTrue();
    }

    @Test
    void smallParts() {
        assertThat(NeighbourException.forStatus(502, "w").kind()).isEqualTo(Kind.TRANSIENT);
        assertThat(NeighbourException.forStatus(504, "w").kind()).isEqualTo(Kind.TRANSIENT);
        assertThat(NeighbourException.forStatus(404, "w").kind()).isEqualTo(Kind.NOT_FOUND);
        assertThat(NeighbourException.forStatus(409, "w").kind()).isEqualTo(Kind.CONFLICT);
        NeighbourException e = NeighbourException.forStatus(500, "w");
        assertThat(e.kind()).isEqualTo(Kind.PERMANENT);
        assertThat(e.status()).isEqualTo(500);
        assertThat(e).hasMessage("w answered 500");

        Deadline none = Deadline.none();
        assertThat(none.passed()).isFalse();
        assertThat(none.remaining()).isGreaterThan(Duration.ofHours(23));
        assertThat(none.cap(Duration.ofSeconds(1)).remaining()).isLessThanOrEqualTo(Duration.ofSeconds(1));
        assertThat(Deadline.in(Duration.ofSeconds(1)).cap(Duration.ofHours(1)).remaining())
                .isLessThanOrEqualTo(Duration.ofSeconds(1));
        assertThat(none.forCall(Duration.ofSeconds(3))).isEqualTo(Duration.ofSeconds(3));
        assertThat(Deadline.in(Duration.ofSeconds(1)).forCall(Duration.ofSeconds(3)))
                .isLessThanOrEqualTo(Duration.ofSeconds(1));
        Deadline passed = Deadline.in(Duration.ofNanos(-5));
        assertThat(passed.passed()).isTrue();
        assertThat(passed.remaining()).isZero();

        Map<String, Object> user = new HashMap<>(Map.of(
                "id",
                "1",
                "username",
                "u",
                "firstName",
                "f",
                "lastName",
                "l",
                "email",
                "e",
                "roles",
                List.of("r"),
                "enabled",
                true,
                "other",
                "x"));
        Map<String, Object> update = UserUpdate.disabled(user);
        assertThat(update).containsOnlyKeys("id", "username", "firstName", "lastName", "email", "roles", "enabled");
        assertThat(update.get("enabled")).isEqualTo(false);
        assertThat(UserUpdate.disabled(Map.of())).containsExactly(Map.entry("enabled", false));

        MDC.clear();
        MDC.put("k", "outer");
        Supplier<String> wrapped = ContextPropagation.wrap(() -> MDC.get("k"));
        MDC.put("k", "changed");
        assertThat(wrapped.get()).isEqualTo("outer");
        assertThat(MDC.get("k")).isEqualTo("changed");
        MDC.clear();
        assertThat(wrapped.get()).isEqualTo("outer");
        assertThat(MDC.getCopyOfContextMap()).isNullOrEmpty();
        MDC.clear();
    }
}
