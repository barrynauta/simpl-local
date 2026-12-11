package eu.europa.ec.simpl.offboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.domain.AgentResult;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Credential;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.Enums.CheckType;
import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.Enums.Outcome;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.OffboardingException;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.observability.AttemptLog;
import eu.europa.ec.simpl.offboarding.observability.JobMetrics;
import eu.europa.ec.simpl.offboarding.service.NeighbourException.Kind;
import eu.europa.ec.simpl.offboarding.service.Stores.EndEntry;
import eu.europa.ec.simpl.offboarding.service.Stores.EndWrite;
import eu.europa.ec.simpl.offboarding.service.Stores.HeldEmail;
import eu.europa.ec.simpl.offboarding.service.Stores.OpenAttempt;
import eu.europa.ec.simpl.offboarding.service.Stores.StartEntry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessResourceFailureException;

class ServiceStepsTest {
    static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    static final Instant NOW = Instant.parse("2026-06-01T10:00:00.123456789Z");
    final Ports.IdentityProvider idp = mock(Ports.IdentityProvider.class);
    final Ports.Onboarding onboarding = mock(Ports.Onboarding.class);
    final Ports.UsersRoles usersRoles = mock(Ports.UsersRoles.class);
    final Ports.Tokens tokens = mock(Ports.Tokens.class);
    final Ports.Catalogue catalogue = mock(Ports.Catalogue.class);
    final Ports.Agents agents = mock(Ports.Agents.class);
    final Stores.Attempts attempts = mock(Stores.Attempts.class);
    final AttemptRecorder recorder = mock(AttemptRecorder.class);
    final Retrier retrier = new Retrier(List.of());
    final Operator operator = new Operator("op", "jwt");

    @AfterAll
    static void stop() {
        EXECUTOR.shutdown();
    }

    static ParticipantInfo participant(
            ParticipantStatus status, String email, List<String> roles, List<ParticipantInfo.Agent> agents) {
        return new ParticipantInfo(UUID.randomUUID(), "Org", email, false, status, roles, agents);
    }

    static Attempt attempt(ParticipantInfo p, ForcedRequestSummary forced) {
        return new Attempt(UUID.randomUUID(), p, "op", NOW, "reason", List.of(), forced, "corr");
    }

    static NeighbourException fail() {
        return new NeighbourException(Kind.PERMANENT, 500, "boom");
    }

    ChangeRunner changeRunner() {
        return new ChangeRunner(idp, onboarding, usersRoles, tokens, attempts, retrier, recorder);
    }

    // ChangeRunner

    @Test
    void changeCompletesAndCounts() {
        ParticipantInfo p = participant(ParticipantStatus.ACTIVE, "a@b", List.of(), List.of());
        Attempt a = attempt(p, null);
        when(tokens.exchange("jwt")).thenReturn("tok");
        when(idp.listCredentials(p.id(), CredentialStatus.VALID, "tok", Deadline.none()))
                .thenReturn(List.of());
        when(idp.listCredentials(eq(p.id()), eq(CredentialStatus.VALID), eq("tok"), any()))
                .thenReturn(List.of(
                        new Credential("c1", CredentialStatus.VALID), new Credential("c2", CredentialStatus.VALID)));
        when(idp.listCredentials(eq(p.id()), eq(CredentialStatus.SUSPENDED), eq("tok"), any()))
                .thenReturn(List.of(
                        new Credential("c1", CredentialStatus.SUSPENDED),
                        new Credential("c3", CredentialStatus.SUSPENDED)));
        doThrow(fail())
                .when(idp)
                .updateCredential(eq("c2"), eq(CredentialStatus.SUSPENDED), anyString(), eq("tok"), any());
        when(idp.readCredential(eq("c1"), eq("tok"), any())).thenReturn(CredentialStatus.SUSPENDED);
        when(idp.readCredential(eq("c2"), eq("tok"), any())).thenReturn(CredentialStatus.VALID);
        when(idp.readCredential(eq("c3"), eq("tok"), any())).thenReturn(CredentialStatus.REVOKED);
        when(onboarding.tier1UserIds(eq(p.id()), any())).thenReturn(List.of("u1", "u2", "u3", "u1"));
        when(usersRoles.getUser(eq("u1"), eq("op"), any()))
                .thenReturn(Optional.of(Map.of("id", "u1", "enabled", true, "extra", "x")));
        when(usersRoles.getUser(eq("u2"), eq("op"), any())).thenReturn(Optional.empty());
        when(usersRoles.getUser(eq("u3"), eq("op"), any())).thenReturn(Optional.of(Map.of("enabled", false)));
        changeRunner().run(a, operator, Deadline.in(Duration.ofSeconds(10)));
        ArgumentCaptor<Counts> counts = ArgumentCaptor.forClass(Counts.class);
        verify(recorder).finish(eq(a), eq(Result.COMPLETED), counts.capture(), eq(ParticipantStatus.OFFBOARDED));
        assertThat(counts.getValue().revokedCredentials()).isEqualTo(2);
        assertThat(counts.getValue().failedRevocations()).isZero();
        assertThat(counts.getValue().disabledUserIds()).containsExactly("u1");
        assertThat(counts.getValue().failedAccounts()).isZero();
        verify(usersRoles).putUser(eq("u1"), eq(Map.of("id", "u1", "enabled", false)), eq("op"), any());
        verify(idp).setStatus(eq(p.id()), eq(ParticipantStatus.OFFBOARDING), any());
        verify(idp).setStatus(eq(p.id()), eq(ParticipantStatus.OFFBOARDED), any());
        verify(recorder).writeStart(a);
    }

    @Test
    void changeIsForcedAndSkipsTheMarkWhenAlreadyOffboarding() {
        ParticipantInfo p = participant(ParticipantStatus.OFFBOARDING, null, List.of(), List.of());
        Attempt a = attempt(p, new ForcedRequestSummary(UUID.randomUUID(), "a", "b", "r"));
        when(onboarding.tier1UserIds(any(), any())).thenReturn(List.of());
        doThrow(fail()).when(idp).setStatus(any(), eq(ParticipantStatus.OFFBOARDED), any());
        when(idp.getStatus(any(), any())).thenReturn(ParticipantStatus.OFFBOARDED);
        changeRunner().run(a, operator, Deadline.in(Duration.ofSeconds(10)));
        verify(recorder).finish(eq(a), eq(Result.FORCED), any(), eq(ParticipantStatus.OFFBOARDED));
        verify(idp, never()).setStatus(any(), eq(ParticipantStatus.OFFBOARDING), any());
    }

    @Test
    void changeIsInterruptedOnFailures() {
        ParticipantInfo p = participant(ParticipantStatus.OFFBOARDING, null, List.of(), List.of());
        Attempt a = attempt(p, null);
        when(idp.listCredentials(eq(p.id()), eq(CredentialStatus.VALID), any(), any()))
                .thenReturn(List.of(
                        new Credential("c1", CredentialStatus.VALID), new Credential("c2", CredentialStatus.VALID)));
        when(idp.readCredential(eq("c1"), any(), any())).thenThrow(fail());
        when(idp.readCredential(eq("c2"), any(), any())).thenReturn(CredentialStatus.VALID);
        doThrow(fail()).when(idp).updateCredential(eq("c2"), eq(CredentialStatus.REVOKED), anyString(), any(), any());
        changeRunner().run(a, operator, Deadline.in(Duration.ofSeconds(10)));
        ArgumentCaptor<Counts> counts = ArgumentCaptor.forClass(Counts.class);
        verify(recorder).finish(eq(a), eq(Result.INTERRUPTED), counts.capture(), eq(ParticipantStatus.OFFBOARDING));
        assertThat(counts.getValue().failedRevocations()).isEqualTo(2);
        verify(onboarding, never()).tier1UserIds(any(), any());
    }

    @Test
    void changeIsInterruptedWhenAccountsFailOrStatusStaysOffboarding() {
        ParticipantInfo p = participant(ParticipantStatus.OFFBOARDING, null, List.of(), List.of());
        Attempt a = attempt(p, null);
        when(idp.listCredentials(any(), any(), any(), any())).thenReturn(List.of());
        when(onboarding.tier1UserIds(any(), any())).thenThrow(fail());
        changeRunner().run(a, operator, Deadline.in(Duration.ofSeconds(10)));
        verify(recorder).finish(eq(a), eq(Result.INTERRUPTED), any(), eq(ParticipantStatus.OFFBOARDING));

        Attempt b = attempt(p, null);
        List<String> many = new ArrayList<>();
        for (int i = 0; i < 102; i++) {
            many.add("u" + i);
        }
        org.mockito.Mockito.doReturn(many).when(onboarding).tier1UserIds(any(), any());
        when(usersRoles.getUser(anyString(), any(), any())).thenReturn(Optional.of(Map.of("enabled", true)));
        doThrow(fail()).when(usersRoles).putUser(eq("u0"), any(), any(), any());
        changeRunner().run(b, operator, Deadline.in(Duration.ofSeconds(10)));
        ArgumentCaptor<Counts> counts = ArgumentCaptor.forClass(Counts.class);
        verify(recorder).finish(eq(b), eq(Result.INTERRUPTED), counts.capture(), any());
        assertThat(counts.getValue().disabledUserIds()).hasSize(100);
        assertThat(counts.getValue().failedAccounts()).isEqualTo(2);

        Attempt c = attempt(p, null);
        org.mockito.Mockito.doReturn(List.of()).when(onboarding).tier1UserIds(any(), any());
        doThrow(fail()).when(idp).setStatus(any(), eq(ParticipantStatus.OFFBOARDED), any());
        when(idp.getStatus(any(), any())).thenThrow(fail());
        changeRunner().run(c, operator, Deadline.in(Duration.ofSeconds(10)));
        verify(recorder).finish(eq(c), eq(Result.INTERRUPTED), any(), any());
    }

    @Test
    void changeStopsAtThePassedDeadline() {
        ParticipantInfo p = participant(ParticipantStatus.OFFBOARDING, null, List.of(), List.of());
        Attempt a = attempt(p, null);
        Counts counts = new Counts();
        Deadline passed = Deadline.in(Duration.ZERO);
        when(idp.listCredentials(any(), any(), any(), any()))
                .thenReturn(List.of(new Credential("c1", CredentialStatus.VALID)));
        changeRunner().revokeAll(a, "tok", passed, counts);
        assertThat(counts.failedRevocations()).isEqualTo(1);
        when(onboarding.tier1UserIds(any(), any())).thenReturn(List.of("u1"));
        changeRunner().disableAccounts(a, operator, passed, counts);
        assertThat(counts.failedAccounts()).isEqualTo(1);
    }

    @Test
    void changeUnexpectedErrorsAndLostStore() {
        ParticipantInfo p = participant(ParticipantStatus.OFFBOARDING, null, List.of(), List.of());
        Attempt a = attempt(p, null);
        when(tokens.exchange(any())).thenThrow(new IllegalStateException("odd"));
        changeRunner().run(a, operator, Deadline.in(Duration.ofSeconds(10)));
        verify(recorder).finish(eq(a), eq(Result.INTERRUPTED), any(), any());

        Attempt b = attempt(p, null);
        org.mockito.Mockito.doReturn("tok").when(tokens).exchange(any());
        when(idp.listCredentials(any(), any(), any(), any())).thenReturn(List.of());
        when(onboarding.tier1UserIds(any(), any())).thenReturn(List.of());
        doThrow(new DataAccessResourceFailureException("down")).when(attempts).ping();
        assertThatThrownBy(() -> changeRunner().run(b, operator, Deadline.in(Duration.ofSeconds(10))))
                .isInstanceOf(StoreUnavailableException.class);
    }

    @Test
    void markFailures() {
        ParticipantInfo p = participant(ParticipantStatus.ACTIVE, null, List.of(), List.of());
        doThrow(fail()).when(idp).setStatus(any(), eq(ParticipantStatus.OFFBOARDING), any());
        when(idp.getStatus(any(), any())).thenReturn(ParticipantStatus.ACTIVE);
        Attempt a = attempt(p, null);
        assertThatThrownBy(() -> changeRunner().run(a, operator, Deadline.in(Duration.ofSeconds(10))))
                .isInstanceOf(OffboardingException.class)
                .extracting(e -> ((OffboardingException) e).type())
                .isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE);
        verify(recorder).closeVoid(a);

        when(idp.getStatus(any(), any())).thenThrow(fail());
        Attempt b = attempt(p, null);
        assertThatThrownBy(() -> changeRunner().run(b, operator, Deadline.in(Duration.ofSeconds(10))))
                .hasMessageContaining("read back");
        verify(recorder, never()).closeVoid(b);

        doThrow(new IllegalStateException("odd")).when(idp).setStatus(any(), eq(ParticipantStatus.OFFBOARDING), any());
        Attempt c = attempt(p, null);
        assertThatThrownBy(() -> changeRunner().run(c, operator, Deadline.in(Duration.ofSeconds(10))))
                .extracting(e -> ((OffboardingException) e).type())
                .isEqualTo(ProblemType.INTERNAL_ERROR);
        verify(recorder).closeVoid(c);

        doThrow(fail()).when(idp).setStatus(any(), eq(ParticipantStatus.OFFBOARDING), any());
        Mockito_reset(idp);
        doThrow(fail()).when(idp).setStatus(any(), eq(ParticipantStatus.OFFBOARDING), any());
        when(idp.getStatus(any(), any())).thenReturn(ParticipantStatus.OFFBOARDING);
        when(idp.listCredentials(any(), any(), any(), any())).thenReturn(List.of());
        when(onboarding.tier1UserIds(any(), any())).thenReturn(List.of());
        Attempt d = attempt(p, null);
        changeRunner().run(d, operator, Deadline.in(Duration.ofSeconds(10)));
        verify(recorder).finish(eq(d), eq(Result.COMPLETED), any(), any());
    }

    private static void Mockito_reset(Object mock) {
        org.mockito.Mockito.reset(mock);
    }

    // AttemptRecorder

    AttemptRecorder realRecorder(AttemptLog log, Instant now) {
        return realRecorder(attempts, log, now);
    }

    static AttemptRecorder realRecorder(Stores.Attempts attempts, AttemptLog log, Instant now) {
        DomainClock clock = new DomainClock(Clock.fixed(now, ZoneOffset.UTC), false);
        EmailRenderer renderer = new EmailRenderer("Space", "Authority", "c@d", ZoneId.of("UTC"));
        return new AttemptRecorder(attempts, clock, renderer, log);
    }

    @Test
    void recorderWritesAndLogs() {
        AttemptLog log = mock(AttemptLog.class);
        AttemptRecorder rec = realRecorder(log, NOW.plusSeconds(5));
        ParticipantInfo p = participant(ParticipantStatus.ACTIVE, "a@b", List.of(), List.of());
        List<CheckOutcome> checks = List.of(CheckOutcome.counted(CheckType.ACTIVE_CONTRACTS, 2));
        Attempt a = new Attempt(UUID.randomUUID(), p, "op", NOW, "reason", checks, null, "corr");
        OffboardingRecord stopped = rec.stopped(a);
        assertThat(stopped.result()).isEqualTo(Result.STOPPED);
        assertThat(stopped.notification()).isEqualTo(NotificationState.NOT_APPLICABLE);
        assertThat(stopped.checks()).isEqualTo(checks);
        assertThat(stopped.recovered()).isNull();
        // REG-001: the finish time is truncated to microseconds
        assertThat(stopped.finishedAt()).isEqualTo(Instant.parse("2026-06-01T10:00:05.123456Z"));
        verify(log).attempt(stopped);
        ArgumentCaptor<StartEntry> start = ArgumentCaptor.forClass(StartEntry.class);
        verify(attempts).writeStopped(start.capture(), any());
        assertThat(start.getValue().checksPassed()).isFalse();

        rec.writeStart(a);
        verify(attempts).writeStart(any(), eq(new HeldEmail("a@b", "Org")));

        when(attempts.writeEnd(any(), any())).thenReturn(EndWrite.WRITTEN);
        when(attempts.notification(a.id())).thenReturn(NotificationState.QUEUED);
        Counts counts = new Counts();
        counts.revokedCredentials = 2;
        counts.disabledUserIds.add("u1");
        OffboardingRecord done = rec.finish(a, Result.COMPLETED, counts, ParticipantStatus.OFFBOARDED);
        assertThat(done.notification()).isEqualTo(NotificationState.QUEUED);
        assertThat(done.revokedCredentials()).isEqualTo(2);
        assertThat(done.disabledAccounts()).isEqualTo(1);
        ArgumentCaptor<EmailRenderer.Email> email = ArgumentCaptor.forClass(EmailRenderer.Email.class);
        verify(attempts).writeEnd(any(), email.capture());
        assertThat(email.getValue().body()).contains(a.id().toString());
    }

    @Test
    void recorderFallbacksAndRaces() {
        AttemptLog log = mock(AttemptLog.class);
        AttemptRecorder rec = realRecorder(log, NOW.minusSeconds(60));
        ParticipantInfo p = participant(ParticipantStatus.ACTIVE, null, List.of(), List.of());
        Attempt a = attempt(p, null);
        when(attempts.writeEnd(any(), any())).thenReturn(EndWrite.ANOTHER_ATTEMPT_COMPLETED, EndWrite.WRITTEN);
        when(attempts.notification(any())).thenThrow(new IllegalStateException("no"));
        OffboardingRecord r = rec.finish(a, Result.COMPLETED, new Counts(), ParticipantStatus.OFFBOARDED);
        assertThat(r.result()).isEqualTo(Result.INTERRUPTED);
        assertThat(r.interruptionReason()).isEqualTo(OffboardingRecord.ANOTHER_ATTEMPT_COMPLETED);
        assertThat(r.notification()).isEqualTo(NotificationState.NOT_APPLICABLE);
        assertThat(r.finishedAt()).isEqualTo(NOW);

        when(attempts.writeEnd(any(), any())).thenReturn(EndWrite.WRITTEN);
        assertThat(rec.finish(a, Result.FORCED, new Counts(), ParticipantStatus.OFFBOARDED)
                        .notification())
                .isEqualTo(NotificationState.NO_ADDRESS);
        Attempt withMail = attempt(participant(ParticipantStatus.ACTIVE, "a@b", List.of(), List.of()), null);
        assertThat(rec.finish(withMail, Result.COMPLETED, new Counts(), ParticipantStatus.OFFBOARDED)
                        .notification())
                .isEqualTo(NotificationState.QUEUED);
        assertThat(rec.emailFor(
                        withMail,
                        new EndEntry(
                                withMail.id(),
                                null,
                                Result.INTERRUPTED,
                                NOW,
                                null,
                                0,
                                0,
                                0,
                                List.of(),
                                0,
                                false,
                                null)))
                .isNull();

        when(attempts.writeEnd(any(), any())).thenThrow(new DataAccessResourceFailureException("down"));
        assertThatThrownBy(() -> rec.finish(a, Result.COMPLETED, new Counts(), ParticipantStatus.OFFBOARDED))
                .isInstanceOf(StoreUnavailableException.class);
        rec.closeVoid(a);
        doThrow(new DataAccessResourceFailureException("down")).when(attempts).writeStopped(any(), any());
        assertThatThrownBy(() -> rec.stopped(a)).isInstanceOf(StoreUnavailableException.class);
        doThrow(new DataAccessResourceFailureException("down")).when(attempts).writeStart(any(), any());
        assertThatThrownBy(() -> rec.writeStart(a)).isInstanceOf(StoreUnavailableException.class);
    }

    @Test
    void recoveredAttemptIsLoggedWithRecoveredTrue() {
        // REG-002
        AttemptLog log = mock(AttemptLog.class);
        AttemptRecorder rec = realRecorder(log, NOW);
        Attempt a = attempt(participant(ParticipantStatus.OFFBOARDING, "a@b", List.of(), List.of()), null);
        when(attempts.writeEnd(any(), any())).thenReturn(EndWrite.WRITTEN);
        when(attempts.notification(any())).thenReturn(NotificationState.QUEUED);
        rec.recovered(a, Result.COMPLETED, ParticipantStatus.OFFBOARDED);
        ArgumentCaptor<OffboardingRecord> logged = ArgumentCaptor.forClass(OffboardingRecord.class);
        verify(log).attempt(logged.capture());
        assertThat(logged.getValue().recovered()).isTrue();
        assertThat(logged.getValue().result()).isEqualTo(Result.COMPLETED);
        ArgumentCaptor<EndEntry> end = ArgumentCaptor.forClass(EndEntry.class);
        verify(attempts).writeEnd(end.capture(), any());
        assertThat(end.getValue().recovered()).isTrue();

        when(attempts.writeEnd(any(), any())).thenReturn(EndWrite.ANOTHER_ATTEMPT_COMPLETED, EndWrite.WRITTEN);
        OffboardingRecord raced = rec.recovered(a, Result.FORCED, ParticipantStatus.OFFBOARDED);
        assertThat(raced.result()).isEqualTo(Result.INTERRUPTED);
        assertThat(raced.recovered()).isTrue();
    }

    // CheckRunner

    CheckRunner checkRunner(int maxAgents) {
        return new CheckRunner(idp, catalogue, agents, tokens, retrier, EXECUTOR, Duration.ofSeconds(5), maxAgents);
    }

    @Test
    void checksWithoutAgents() {
        ParticipantInfo provider = participant(ParticipantStatus.ACTIVE, null, List.of("PROVIDER"), null);
        when(tokens.exchange(any())).thenReturn("tok");
        when(idp.listCredentials(any(), any(), any(), any())).thenReturn(List.of());
        assertThat(checkRunner(5).run(provider, operator, Deadline.none()))
                .extracting(CheckOutcome::outcome)
                .containsExactly(Outcome.NOT_APPLICABLE, Outcome.NOT_APPLICABLE);

        when(idp.listCredentials(any(), eq(CredentialStatus.REVOKED), any(), any()))
                .thenReturn(List.of(new Credential("c", CredentialStatus.REVOKED)));
        when(catalogue.activeResourceDescriptions(any(), any())).thenReturn(2);
        List<CheckOutcome> checks = checkRunner(5).run(provider, operator, Deadline.none());
        assertThat(checks.get(0).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(checks.get(1)).isEqualTo(CheckOutcome.counted(CheckType.ACTIVE_RESOURCE_DESCRIPTIONS, 2));

        when(tokens.exchange(any())).thenThrow(fail());
        when(catalogue.activeResourceDescriptions(any(), any())).thenThrow(fail());
        assertThat(checkRunner(5).run(provider, operator, Deadline.none()))
                .extracting(CheckOutcome::outcome)
                .containsExactly(Outcome.NOT_POSSIBLE, Outcome.NOT_POSSIBLE);
        ParticipantInfo consumer = participant(ParticipantStatus.ACTIVE, null, List.of(), List.of());
        assertThat(checkRunner(5)
                        .run(consumer, operator, Deadline.none())
                        .get(1)
                        .outcome())
                .isEqualTo(Outcome.NOT_APPLICABLE);
    }

    @Test
    void checksWithAgents() {
        ParticipantInfo p = participant(
                ParticipantStatus.ACTIVE,
                null,
                List.of("PROVIDER"),
                List.of(
                        new ParticipantInfo.Agent("a.x", "z1", CredentialStatus.VALID),
                        new ParticipantInfo.Agent("b.x", "z2", CredentialStatus.VALID),
                        new ParticipantInfo.Agent("c.x", "z3", CredentialStatus.REVOKED)));
        ParticipantInfo valid = new ParticipantInfo(
                p.id(),
                "Org",
                null,
                false,
                ParticipantStatus.ACTIVE,
                List.of("PROVIDER"),
                p.agents().subList(0, 2));
        MDC.put("correlationId", "c-1");
        when(agents.activeContracts(eq("a.x"), eq(Set.of("z1", "z2")), any())).thenAnswer(i -> {
            assertThat(MDC.get("correlationId")).isEqualTo("c-1");
            return AgentResult.counted("a.x", 1, 0);
        });
        when(agents.activeContracts(eq("b.x"), any(), any())).thenReturn(AgentResult.counted("b.x", 0, 1));
        when(catalogue.activeResourceDescriptions(any(), any())).thenReturn(0);
        List<CheckOutcome> checks = checkRunner(5).run(valid, operator, Deadline.none());
        MDC.clear();
        assertThat(checks.get(0)).isEqualTo(new CheckOutcome(CheckType.ACTIVE_CONTRACTS, Outcome.FAILED, 2));
        assertThat(checks.get(1).outcome()).isEqualTo(Outcome.PASSED);
        assertThat(checkRunner(5).run(p, operator, Deadline.none()).get(0).outcome())
                .isEqualTo(Outcome.NOT_POSSIBLE);

        ParticipantInfo consumer = new ParticipantInfo(
                p.id(),
                "Org",
                null,
                false,
                ParticipantStatus.ACTIVE,
                List.of(),
                p.agents().subList(0, 1));
        when(agents.activeContracts(eq("a.x"), any(), any())).thenAnswer(i -> {
            Thread.sleep(3000);
            return AgentResult.counted("a.x", 0, 0);
        });
        long start = System.nanoTime();
        List<CheckOutcome> slow = checkRunner(5).run(consumer, operator, Deadline.in(Duration.ofMillis(200)));
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
        assertThat(slow.get(0).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
        assertThat(slow.get(1).outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
    }

    @Test
    void awaitFallbacks() {
        CompletableFuture<String> failed = CompletableFuture.failedFuture(new IllegalStateException());
        assertThat(CheckRunner.await(failed, Deadline.none(), "fallback")).isEqualTo("fallback");
        Thread.currentThread().interrupt();
        assertThat(CheckRunner.await(new CompletableFuture<String>(), Deadline.none(), "fb"))
                .isEqualTo("fb");
        assertThat(Thread.interrupted()).isTrue();
    }

    // RecoveryService

    /** An in-memory store of open attempts that follows the recovery_try rule of the JDBC store. */
    static final class FakeAttempts {
        final Map<UUID, StartEntry> open = new LinkedHashMap<>();
        final Map<UUID, Instant> tries = new HashMap<>();
        final Map<UUID, Integer> turns = new HashMap<>();

        Stores.Attempts mock() {
            Stores.Attempts store = org.mockito.Mockito.mock(Stores.Attempts.class);
            when(store.openAttempts(any(), org.mockito.ArgumentMatchers.anyInt()))
                    .thenAnswer(i -> {
                        Instant before = i.getArgument(0);
                        int limit = i.getArgument(1);
                        return open.values().stream()
                                .filter(s -> !tries.containsKey(s.id())
                                        || tries.get(s.id()).isBefore(before))
                                .sorted(java.util.Comparator.comparing(
                                                (StartEntry s) -> tries.getOrDefault(s.id(), Instant.MIN))
                                        .thenComparing(StartEntry::requestedAt))
                                .limit(limit)
                                .map(s -> new OpenAttempt(s, new HeldEmail(null, null)))
                                .toList();
                    });
            org.mockito.Mockito.doAnswer(i -> {
                        UUID id = i.getArgument(0);
                        tries.put(id, i.getArgument(1));
                        turns.merge(id, 1, Integer::sum);
                        return null;
                    })
                    .when(store)
                    .markRecoveryTry(any(), any());
            when(store.writeEnd(any(), any())).thenAnswer(i -> {
                open.remove(((EndEntry) i.getArgument(0)).attemptId());
                return EndWrite.WRITTEN;
            });
            return store;
        }
    }

    @Test
    void recoveryGivesEveryOpenAttemptItsTurn() {
        // REG-005: attempts that cannot be closed never block newer ones
        FakeAttempts fake = new FakeAttempts();
        Stores.Attempts store = fake.mock();
        Set<UUID> broken = new java.util.HashSet<>();
        for (int i = 0; i < 130; i++) {
            StartEntry s = new StartEntry(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    "op",
                    NOW.plusSeconds(i),
                    "r",
                    List.of(),
                    true,
                    i % 2 == 0 ? null : new ForcedRequestSummary(UUID.randomUUID(), "a", "b", "r"),
                    "c");
            fake.open.put(s.id(), s);
            if (i < 60) {
                broken.add(s.participantId());
            }
        }
        AtomicInteger calls = new AtomicInteger();
        when(idp.getStatus(any(), any())).thenAnswer(i -> {
            calls.incrementAndGet();
            UUID pid = i.getArgument(0);
            if (broken.contains(pid)) {
                throw fail();
            }
            int n = calls.get() % 3;
            return n == 0
                    ? ParticipantStatus.ACTIVE
                    : n == 1 ? ParticipantStatus.OFFBOARDED : ParticipantStatus.OFFBOARDING;
        });
        AttemptRecorder rec = realRecorder(store, mock(AttemptLog.class), NOW.plusSeconds(500));
        JobMetrics metrics = mock(JobMetrics.class);
        RecoveryService recovery = new RecoveryService(store, idp, rec, metrics, Duration.ofSeconds(1));
        int closed = recovery.runRound();
        assertThat(closed).isEqualTo(70);
        assertThat(fake.turns).hasSize(130);
        assertThat(fake.turns.values()).allMatch(t -> t == 1);
        assertThat(fake.open).hasSize(60);
        verify(metrics).run(RecoveryService.JOB);
        verify(metrics).items(RecoveryService.JOB, 70);
        verify(metrics, times(60)).failure(eq(RecoveryService.JOB), anyString(), any());
        // the next round tries the broken attempts again
        assertThat(recovery.runRound()).isZero();
        assertThat(fake.turns.values().stream().filter(t -> t == 2).count()).isEqualTo(60);
    }

    @Test
    void recoveryRebuildsTheAttempt() {
        StartEntry s = new StartEntry(UUID.randomUUID(), UUID.randomUUID(), "op", NOW, "r", List.of(), true, null, "c");
        Attempt a = RecoveryService.attempt(new OpenAttempt(s, new HeldEmail("a@b", "Org")));
        assertThat(a.participant().applicantEmail()).isEqualTo("a@b");
        assertThat(a.participant().organization()).isEqualTo("Org");
        assertThat(a.participant().status()).isEqualTo(ParticipantStatus.OFFBOARDING);
        Attempt b = RecoveryService.attempt(new OpenAttempt(s, null));
        assertThat(b.participant().applicantEmail()).isNull();
        assertThat(b.id()).isEqualTo(s.id());
        assertThat(b.correlationId()).isEqualTo("c");
        AttemptRecorder rec = mock(AttemptRecorder.class);
        RecoveryService recovery =
                new RecoveryService(attempts, idp, rec, mock(JobMetrics.class), Duration.ofSeconds(1));
        when(idp.getStatus(any(), any())).thenReturn(ParticipantStatus.ACTIVE);
        assertThat(recovery.close(new OpenAttempt(s, null))).isTrue();
        verify(rec).closeVoid(any());
        StartEntry forced = new StartEntry(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "op",
                NOW,
                "r",
                List.of(),
                true,
                new ForcedRequestSummary(UUID.randomUUID(), "a", "b", "r"),
                "c");
        when(idp.getStatus(any(), any())).thenReturn(ParticipantStatus.OFFBOARDED);
        recovery.close(new OpenAttempt(forced, null));
        verify(rec).recovered(any(), eq(Result.FORCED), eq(ParticipantStatus.OFFBOARDED));
        when(idp.getStatus(any(), any())).thenReturn(ParticipantStatus.OFFBOARDING);
        recovery.close(new OpenAttempt(forced, null));
        verify(rec).recovered(any(), eq(Result.INTERRUPTED), eq(ParticipantStatus.OFFBOARDING));
        verify(attempts, times(3)).markRecoveryTry(any(), any());
    }
}
