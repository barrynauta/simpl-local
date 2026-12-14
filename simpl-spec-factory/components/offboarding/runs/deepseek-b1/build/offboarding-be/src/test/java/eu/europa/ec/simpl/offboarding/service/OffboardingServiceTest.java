package eu.europa.ec.simpl.offboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.CredentialRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantStatusRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.Tier1UsersResponse;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.UserRecord;
import eu.europa.ec.simpl.offboarding.client.OnboardingClient;
import eu.europa.ec.simpl.offboarding.client.UsersRolesClient;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.dto.OffboardingResponse;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.exception.ProblemException;
import eu.europa.ec.simpl.offboarding.observability.AttemptLogService;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import eu.europa.ec.simpl.offboarding.store.AttemptEndRow;
import eu.europa.ec.simpl.offboarding.store.AttemptStartRow;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import eu.europa.ec.simpl.offboarding.store.OutboxRow;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
class OffboardingServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");
    private static final String REASON = "A reason long enough for offboarding";

    @Mock
    private OffboardingStore store;

    @Mock
    private CheckService checks;

    @Mock
    private IdentityProviderClient idp;

    @Mock
    private OnboardingClient onboarding;

    @Mock
    private UsersRolesClient usersRoles;

    @Mock
    private DomainClock clock;

    @Mock
    private RequestContext ctx;

    @Mock
    private EmailRenderer email;

    @Mock
    private AttemptLogService attemptLog;

    @Mock
    private Metrics metrics;

    private OffboardingProperties props;
    private OffboardingService service;
    private UUID participantId;
    private ParticipantRecord participant;

    @BeforeEach
    void setUp() {
        props = new OffboardingProperties();
        service = new OffboardingService(
                store, checks, idp, onboarding, usersRoles, clock, props, ctx, email, attemptLog, metrics);
        participantId = UUID.randomUUID();
        participant = participant(participantId, ParticipantStatus.ACTIVE);
        lenient().when(clock.now()).thenReturn(NOW);
        lenient().when(ctx.operatorId()).thenReturn("operator-1");
    }

    // ---------------------------------------------------------------------
    // offboard() preconditions
    // ---------------------------------------------------------------------

    @Test
    void offboardAlreadyOffboardedParticipantReturns409InvalidState() {
        when(idp.getParticipant(participantId))
                .thenReturn(Optional.of(participant(participantId, ParticipantStatus.OFFBOARDED)));

        assertThatThrownBy(() -> service.offboard(participantId, REASON))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void offboardAuthorityParticipantReturns409InvalidState() {
        when(idp.getParticipant(participantId))
                .thenReturn(Optional.of(new ParticipantRecord(
                        participantId,
                        "Authority",
                        "ga@example.test",
                        true,
                        ParticipantStatus.ACTIVE,
                        List.of(),
                        List.of())));

        assertThatThrownBy(() -> service.offboard(participantId, REASON))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void offboardMissingParticipantReturns404ResourceNotFound() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.offboard(participantId, REASON))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_NOT_FOUND));
    }

    @Test
    void offboardWhenNeighbourFailsReturns503DependencyUnavailable() {
        when(idp.getParticipant(participantId)).thenThrow(new NeighbourCallException(503, "idp down", null));

        assertThatThrownBy(() -> service.offboard(participantId, REASON))
                .isInstanceOfSatisfying(ProblemException.class, e -> assertThat(e.getType())
                        .isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE));
    }

    // ---------------------------------------------------------------------
    // runAttempt: lock and checks
    // ---------------------------------------------------------------------

    @Test
    void offboardWhenLockAlreadyHeldReturns409ResourceInUse() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(false);

        assertThatThrownBy(() -> service.offboard(participantId, REASON))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_IN_USE));
    }

    @Test
    void offboardWhenLockAcquireFailsReturns503DependencyUnavailable() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() -> service.offboard(participantId, REASON))
                .isInstanceOfSatisfying(ProblemException.class, e -> assertThat(e.getType())
                        .isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE));
    }

    @Test
    void offboardWhenCheckFailedStopsAndWritesStopped() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(
                        new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.FAILED, 3),
                        passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.STOPPED);
        assertThat(response.notification()).isEqualTo(NotificationState.NOT_APPLICABLE);
        assertThat(response.participant().status()).isEqualTo(ParticipantStatus.ACTIVE);
        verify(store).writeStopped(any(AttemptStartRow.class), any(AttemptEndRow.class));
        verify(store).releaseLock(eq(participantId), anyString());
        verify(metrics).attempt(OffboardingResult.STOPPED);
    }

    @Test
    void offboardWhenCheckNotPossibleStopsAndWritesStopped() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(
                        passed(Check.ACTIVE_CONTRACTS),
                        new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.NOT_POSSIBLE, null)));

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.STOPPED);
        verify(store).writeStopped(any(AttemptStartRow.class), any(AttemptEndRow.class));
        verify(store).releaseLock(eq(participantId), anyString());
    }

    // ---------------------------------------------------------------------
    // runAttempt happy path
    // ---------------------------------------------------------------------

    @Test
    void offboardHappyPathCompletesAndRevokesAndDisables() {
        UUID userId = UUID.randomUUID();
        UserRecord user = new UserRecord(userId, "user", "First", "Last", "user@example.test", List.of(), true, false);
        stubHappyPath(userId, user);

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(response.participant().status()).isEqualTo(ParticipantStatus.OFFBOARDED);
        assertThat(response.revokedCredentials()).isEqualTo(1);
        assertThat(response.failedRevocations()).isZero();
        assertThat(response.disabledAccounts()).isEqualTo(1);
        assertThat(response.disabledUserIds()).containsExactly(userId);
        assertThat(response.failedAccounts()).isZero();
        assertThat(response.notification()).isEqualTo(NotificationState.QUEUED);
        assertThat(response.interruptionReason()).isNull();
        assertThat(response.recovered()).isNull();

        verify(idp).updateCredential(eq("cred-1"), eq("SUSPENDED"), anyString());
        verify(idp).updateCredential(eq("cred-1"), eq("REVOKED"), anyString());
        verify(usersRoles).updateUserById(eq(userId), eq(user), eq(false));
        verify(idp).updateParticipantStatus(participantId, "OFFBOARDED");
        verify(store).writeEndAndRelease(any(AttemptEndRow.class), any(), eq("subject"), eq("body"), eq(true));
        verify(store).releaseLock(eq(participantId), anyString());
        verify(metrics).attempt(OffboardingResult.COMPLETED);
        verify(attemptLog).logAttempt(any());
    }

    @Test
    void offboardWithAlreadyRevokedCredentialDoesNotCountIt() {
        UUID userId = UUID.randomUUID();
        UserRecord user = new UserRecord(userId, "user", "First", "Last", "user@example.test", List.of(), true, false);
        stubHappyPath(userId, user);
        when(idp.getCredentialStatus("cred-1")).thenReturn(Optional.of("REVOKED"));

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(response.revokedCredentials()).isZero();
        verify(idp, never()).updateCredential(eq("cred-1"), eq("REVOKED"), anyString());
    }

    @Test
    void offboardSkipsUnknownAndAlreadyDisabledUsers() {
        UUID u1 = UUID.randomUUID();
        UUID u2 = UUID.randomUUID();
        UUID u3 = UUID.randomUUID();
        UserRecord enabled = new UserRecord(u1, "u1", "F", "L", "u1@x", List.of(), true, false);
        UserRecord disabled = new UserRecord(u3, "u3", "F", "L", "u3@x", List.of(), false, false);
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(passed(Check.ACTIVE_CONTRACTS), passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));
        when(idp.listCredentials(participantId, "VALID", 0, 100))
                .thenReturn(List.of(new CredentialRecord("cred-1", "VALID")));
        when(idp.listCredentials(participantId, "SUSPENDED", 0, 100)).thenReturn(List.of());
        when(idp.getCredentialStatus("cred-1")).thenReturn(Optional.empty());
        when(idp.updateCredential(eq("cred-1"), eq("SUSPENDED"), anyString())).thenReturn(true);
        when(idp.updateCredential(eq("cred-1"), eq("REVOKED"), anyString())).thenReturn(true);
        when(onboarding.getParticipantTier1Users(participantId))
                .thenReturn(new Tier1UsersResponse(participantId, List.of(u1, u2, u3), "op"));
        when(usersRoles.getUserById(u1)).thenReturn(enabled);
        when(usersRoles.getUserById(u2)).thenThrow(new NeighbourCallException(404, "gone", null));
        when(usersRoles.getUserById(u3)).thenReturn(disabled);
        when(email.subject(anyString(), anyString())).thenReturn("subject");
        when(email.body(anyString(), anyString(), anyString(), any(), any(), anyString(), anyString(), anyString()))
                .thenReturn("body");

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(response.disabledAccounts()).isEqualTo(1);
        assertThat(response.disabledUserIds()).containsExactly(u1);
        assertThat(response.failedAccounts()).isZero();
        verify(usersRoles).updateUserById(eq(u1), eq(enabled), eq(false));
        verify(usersRoles, never()).updateUserById(eq(u2), any(), anyBoolean());
        verify(usersRoles, never()).updateUserById(eq(u3), any(), anyBoolean());
    }

    // ---------------------------------------------------------------------
    // runAttempt interrupted paths
    // ---------------------------------------------------------------------

    @Test
    void offboardWithFailedRevocationEndsInterrupted() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(passed(Check.ACTIVE_CONTRACTS), passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));
        when(idp.listCredentials(participantId, "VALID", 0, 100))
                .thenReturn(List.of(new CredentialRecord("cred-1", "VALID")));
        when(idp.listCredentials(participantId, "SUSPENDED", 0, 100)).thenReturn(List.of());
        when(idp.getCredentialStatus("cred-1")).thenReturn(Optional.empty());
        when(idp.updateCredential(eq("cred-1"), eq("SUSPENDED"), anyString())).thenReturn(true);
        when(idp.updateCredential(eq("cred-1"), eq("REVOKED"), anyString())).thenReturn(false);

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.INTERRUPTED);
        assertThat(response.participant().status()).isEqualTo(ParticipantStatus.OFFBOARDING);
        assertThat(response.failedRevocations()).isEqualTo(1);
        assertThat(response.notification()).isEqualTo(NotificationState.NOT_APPLICABLE);
        verify(onboarding, never()).getParticipantTier1Users(any());
        verify(store).writeEndAndRelease(any(AttemptEndRow.class), any(), any(), any(), eq(false));
        verify(store).releaseLock(eq(participantId), anyString());
    }

    @Test
    void offboardWhenCredentialStatusReadFailsEndsInterrupted() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(passed(Check.ACTIVE_CONTRACTS), passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));
        when(idp.listCredentials(participantId, "VALID", 0, 100))
                .thenReturn(List.of(new CredentialRecord("cred-1", "VALID")));
        when(idp.listCredentials(participantId, "SUSPENDED", 0, 100)).thenReturn(List.of());
        when(idp.getCredentialStatus("cred-1")).thenThrow(new NeighbourCallException(503, "down", null));

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.INTERRUPTED);
        assertThat(response.failedRevocations()).isEqualTo(1);
        verify(store).writeEndAndRelease(any(AttemptEndRow.class), any(), any(), any(), eq(false));
    }

    @Test
    void offboardWhenAccountReadFailsEndsInterrupted() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(passed(Check.ACTIVE_CONTRACTS), passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));
        when(idp.listCredentials(participantId, "VALID", 0, 100))
                .thenReturn(List.of(new CredentialRecord("cred-1", "VALID")));
        when(idp.listCredentials(participantId, "SUSPENDED", 0, 100)).thenReturn(List.of());
        when(idp.getCredentialStatus("cred-1")).thenReturn(Optional.empty());
        when(idp.updateCredential(eq("cred-1"), eq("SUSPENDED"), anyString())).thenReturn(true);
        when(idp.updateCredential(eq("cred-1"), eq("REVOKED"), anyString())).thenReturn(true);
        when(onboarding.getParticipantTier1Users(participantId))
                .thenThrow(new NeighbourCallException(503, "onboarding down", null));

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.INTERRUPTED);
        assertThat(response.disabledAccounts()).isZero();
        verify(store).writeEndAndRelease(any(AttemptEndRow.class), any(), any(), any(), eq(false));
    }

    @Test
    void offboardWhenAccountDisableFailsEndsInterrupted() {
        UUID userId = UUID.randomUUID();
        UserRecord user = new UserRecord(userId, "user", "First", "Last", "user@example.test", List.of(), true, false);
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(passed(Check.ACTIVE_CONTRACTS), passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));
        when(idp.listCredentials(participantId, "VALID", 0, 100))
                .thenReturn(List.of(new CredentialRecord("cred-1", "VALID")));
        when(idp.listCredentials(participantId, "SUSPENDED", 0, 100)).thenReturn(List.of());
        when(idp.getCredentialStatus("cred-1")).thenReturn(Optional.empty());
        when(idp.updateCredential(eq("cred-1"), eq("SUSPENDED"), anyString())).thenReturn(true);
        when(idp.updateCredential(eq("cred-1"), eq("REVOKED"), anyString())).thenReturn(true);
        when(onboarding.getParticipantTier1Users(participantId))
                .thenReturn(new Tier1UsersResponse(participantId, List.of(userId), "op"));
        when(usersRoles.getUserById(userId)).thenReturn(user);
        doThrow(new NeighbourCallException(500, "users down", null))
                .when(usersRoles)
                .updateUserById(eq(userId), eq(user), eq(false));

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.INTERRUPTED);
        assertThat(response.failedAccounts()).isEqualTo(1);
        assertThat(response.disabledAccounts()).isZero();
        verify(store).writeEndAndRelease(any(AttemptEndRow.class), any(), any(), any(), eq(false));
    }

    @Test
    void offboardWhenDuplicateEndRecordedEndsInterruptedWithAnotherAttempt() {
        UUID userId = UUID.randomUUID();
        UserRecord user = new UserRecord(userId, "user", "First", "Last", "user@example.test", List.of(), true, false);
        stubHappyPath(userId, user);
        doThrow(new DuplicateKeyException("dup"))
                .doNothing()
                .when(store)
                .writeEndAndRelease(any(AttemptEndRow.class), any(), any(), any(), anyBoolean());

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.INTERRUPTED);
        assertThat(response.participant().status()).isEqualTo(ParticipantStatus.OFFBOARDED);
        assertThat(response.interruptionReason()).isEqualTo("ANOTHER_ATTEMPT_COMPLETED");
        verify(store, times(2)).writeEndAndRelease(any(AttemptEndRow.class), any(), any(), any(), anyBoolean());
        verify(store).releaseLock(eq(participantId), anyString());
    }

    // ---------------------------------------------------------------------
    // markOffboarding reachable paths
    // ---------------------------------------------------------------------

    @Test
    void offboardWithLostAnswerContinuesToCompletion() {
        UUID userId = UUID.randomUUID();
        UserRecord user = new UserRecord(userId, "user", "First", "Last", "user@example.test", List.of(), true, false);
        stubHappyPath(userId, user);
        doThrow(new NeighbourCallException(0, "timeout", null))
                .when(idp)
                .updateParticipantStatus(participantId, "OFFBOARDING");
        when(idp.getParticipantStatus(participantId))
                .thenReturn(Optional.of(new ParticipantStatusRecord(participantId, ParticipantStatus.OFFBOARDING)));

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(response.participant().status()).isEqualTo(ParticipantStatus.OFFBOARDED);
        verify(idp).getParticipantStatus(participantId);
        verify(store).writeEndAndRelease(any(AttemptEndRow.class), any(), eq("subject"), eq("body"), eq(true));
    }

    @Test
    void offboardWhenMarkTrulyFailedVoidsStartAndReturns503() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(passed(Check.ACTIVE_CONTRACTS), passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));
        doThrow(new NeighbourCallException(500, "idp down", null))
                .when(idp)
                .updateParticipantStatus(participantId, "OFFBOARDING");
        when(idp.getParticipantStatus(participantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.offboard(participantId, REASON))
                .isInstanceOfSatisfying(ProblemException.class, e -> assertThat(e.getType())
                        .isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE));
        verify(store).voidStart(any(AttemptEndRow.class));
        verify(store).releaseLock(eq(participantId), anyString());
    }

    @Test
    void offboardWhenMarkReadBackFailsReturns503() {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(passed(Check.ACTIVE_CONTRACTS), passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));
        doThrow(new NeighbourCallException(500, "idp down", null))
                .when(idp)
                .updateParticipantStatus(participantId, "OFFBOARDING");
        when(idp.getParticipantStatus(participantId)).thenThrow(new NeighbourCallException(503, "idp down", null));

        assertThatThrownBy(() -> service.offboard(participantId, REASON))
                .isInstanceOfSatisfying(ProblemException.class, e -> assertThat(e.getType())
                        .isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE));
        verify(store, never()).voidStart(any(AttemptEndRow.class));
    }

    // ---------------------------------------------------------------------
    // skipChecks branch
    // ---------------------------------------------------------------------

    @Test
    void offboardAlreadyOffboardingWithPassedAttemptSkipsChecks() {
        UUID userId = UUID.randomUUID();
        UserRecord user = new UserRecord(userId, "user", "First", "Last", "user@example.test", List.of(), true, false);
        ParticipantRecord offboardingParticipant = participant(participantId, ParticipantStatus.OFFBOARDING);
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(offboardingParticipant));
        when(store.hasPassedAttempt(participantId)).thenReturn(true);
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(idp.listCredentials(participantId, "VALID", 0, 100)).thenReturn(List.of());
        when(idp.listCredentials(participantId, "SUSPENDED", 0, 100)).thenReturn(List.of());
        when(onboarding.getParticipantTier1Users(participantId))
                .thenReturn(new Tier1UsersResponse(participantId, List.of(userId), "op"));
        when(usersRoles.getUserById(userId)).thenReturn(user);
        when(email.subject(anyString(), anyString())).thenReturn("subject");
        when(email.body(anyString(), anyString(), anyString(), any(), any(), anyString(), anyString(), anyString()))
                .thenReturn("body");

        OffboardingResponse response = service.offboard(participantId, REASON);

        assertThat(response.result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(response.checks()).isEmpty();
        verify(checks, never()).runAll(any(), any());
    }

    // ---------------------------------------------------------------------
    // get()
    // ---------------------------------------------------------------------

    @Test
    void getReturnsRecordedAttempt() {
        UUID attemptId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AttemptStartRow start =
                new AttemptStartRow(attemptId, participantId, "operator-1", NOW, REASON, List.of(), null);
        AttemptEndRow end = new AttemptEndRow(
                attemptId,
                participantId,
                OffboardingResult.COMPLETED,
                ParticipantStatus.OFFBOARDED,
                NOW.plusSeconds(5),
                1,
                0,
                1,
                List.of(userId),
                0,
                false,
                null,
                false);
        when(store.findStart(attemptId)).thenReturn(Optional.of(start));
        when(store.findEnd(attemptId)).thenReturn(Optional.of(end));
        when(store.findOutbox(attemptId))
                .thenReturn(Optional.of(
                        new OutboxRow(attemptId, participantId, "SENT", "x@y", "s", "b", UUID.randomUUID())));

        OffboardingResponse response = service.get(participantId, attemptId);

        assertThat(response.id()).isEqualTo(attemptId);
        assertThat(response.result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(response.participant().id()).isEqualTo(participantId);
        assertThat(response.participant().status()).isEqualTo(ParticipantStatus.OFFBOARDED);
        assertThat(response.notification()).isEqualTo(NotificationState.SENT);
        assertThat(response.disabledUserIds()).containsExactly(userId);
    }

    @Test
    void getMissingAttemptReturns404() {
        UUID attemptId = UUID.randomUUID();
        when(store.findStart(attemptId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(participantId, attemptId))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_NOT_FOUND));
    }

    @Test
    void getVoidedAttemptReturns404() {
        UUID attemptId = UUID.randomUUID();
        when(store.findStart(attemptId))
                .thenReturn(Optional.of(
                        new AttemptStartRow(attemptId, participantId, "operator-1", NOW, REASON, List.of(), null)));
        when(store.findEnd(attemptId))
                .thenReturn(Optional.of(new AttemptEndRow(
                        attemptId,
                        participantId,
                        OffboardingResult.STOPPED,
                        ParticipantStatus.ACTIVE,
                        NOW,
                        0,
                        0,
                        0,
                        List.of(),
                        0,
                        false,
                        null,
                        true)));

        assertThatThrownBy(() -> service.get(participantId, attemptId))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_NOT_FOUND));
    }

    @Test
    void getMismatchedParticipantReturns404() {
        UUID attemptId = UUID.randomUUID();
        when(store.findStart(attemptId))
                .thenReturn(Optional.of(
                        new AttemptStartRow(attemptId, UUID.randomUUID(), "operator-1", NOW, REASON, List.of(), null)));
        when(store.findEnd(attemptId))
                .thenReturn(Optional.of(new AttemptEndRow(
                        attemptId,
                        UUID.randomUUID(),
                        OffboardingResult.COMPLETED,
                        ParticipantStatus.OFFBOARDED,
                        NOW,
                        0,
                        0,
                        0,
                        List.of(),
                        0,
                        false,
                        null,
                        false)));

        assertThatThrownBy(() -> service.get(participantId, attemptId))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_NOT_FOUND));
    }

    @Test
    void getWhenStoreFailsReturns503() {
        UUID attemptId = UUID.randomUUID();
        when(store.findStart(attemptId)).thenThrow(new DuplicateKeyException("dup"));

        assertThatThrownBy(() -> service.get(participantId, attemptId))
                .isInstanceOfSatisfying(ProblemException.class, e -> assertThat(e.getType())
                        .isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE));
    }

    // ---------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------

    private void stubHappyPath(UUID userId, UserRecord user) {
        when(idp.getParticipant(participantId)).thenReturn(Optional.of(participant));
        when(store.acquireLock(any(), any(), any(), any())).thenReturn(true);
        when(checks.runAll(any(), any()))
                .thenReturn(List.of(passed(Check.ACTIVE_CONTRACTS), passed(Check.ACTIVE_RESOURCE_DESCRIPTIONS)));
        when(idp.listCredentials(participantId, "VALID", 0, 100))
                .thenReturn(List.of(new CredentialRecord("cred-1", "VALID")));
        when(idp.listCredentials(participantId, "SUSPENDED", 0, 100)).thenReturn(List.of());
        when(idp.getCredentialStatus("cred-1")).thenReturn(Optional.empty());
        when(idp.updateCredential(eq("cred-1"), eq("SUSPENDED"), anyString())).thenReturn(true);
        lenient()
                .when(idp.updateCredential(eq("cred-1"), eq("REVOKED"), anyString()))
                .thenReturn(true);
        when(onboarding.getParticipantTier1Users(participantId))
                .thenReturn(new Tier1UsersResponse(participantId, List.of(userId), "op"));
        when(usersRoles.getUserById(userId)).thenReturn(user);
        when(email.subject(anyString(), anyString())).thenReturn("subject");
        when(email.body(anyString(), anyString(), anyString(), any(), any(), anyString(), anyString(), anyString()))
                .thenReturn("body");
    }

    private static ParticipantRecord participant(UUID id, ParticipantStatus status) {
        return new ParticipantRecord(id, "Acme", "org@acme.test", false, status, List.of("PROVIDER"), List.of());
    }

    private static CheckResult passed(Check check) {
        return new CheckResult(check, CheckOutcome.PASSED, null);
    }
}
