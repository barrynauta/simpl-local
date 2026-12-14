package eu.europa.ec.simpl.offboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestListResponse;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestResponse;
import eu.europa.ec.simpl.offboarding.dto.OffboardingResponse;
import eu.europa.ec.simpl.offboarding.exception.ProblemException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import eu.europa.ec.simpl.offboarding.store.AttemptEndRow;
import eu.europa.ec.simpl.offboarding.store.AttemptStartRow;
import eu.europa.ec.simpl.offboarding.store.ForcedRequestRow;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;

@ExtendWith(MockitoExtension.class)
class ForcedRequestServiceTest {

    private static final UUID PARTICIPANT_ID = UUID.randomUUID();
    private static final UUID REQUEST_ID = UUID.randomUUID();
    private static final UUID ATTEMPT_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    private OffboardingStore store;

    @Mock
    private OffboardingService offboarding;

    @Mock
    private IdentityProviderClient idp;

    @Mock
    private DomainClock clock;

    @Mock
    private RequestContext ctx;

    private final OffboardingProperties props = new OffboardingProperties();

    private ForcedRequestService service() {
        return new ForcedRequestService(store, offboarding, idp, clock, props, ctx);
    }

    private static ParticipantRecord activeParticipant() {
        return new ParticipantRecord(
                PARTICIPANT_ID, "Org", "a@example.com", false, ParticipantStatus.ACTIVE, List.of(), List.of());
    }

    private static ParticipantRecord participantWithStatus(ParticipantStatus status, boolean authority) {
        return new ParticipantRecord(PARTICIPANT_ID, "Org", "a@example.com", authority, status, List.of(), List.of());
    }

    private static AttemptEndRow stoppedEnd() {
        return new AttemptEndRow(
                ATTEMPT_ID,
                PARTICIPANT_ID,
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
                false);
    }

    private static AttemptStartRow startRow(List<CheckResult> checks) {
        return new AttemptStartRow(ATTEMPT_ID, PARTICIPANT_ID, "op1", NOW, "reason", checks, null);
    }

    private static ForcedRequestRow pendingRow(String requestedBy, Instant expiresAt) {
        return new ForcedRequestRow(
                REQUEST_ID,
                PARTICIPANT_ID,
                ForcedRequestState.PENDING,
                "a reason for the request",
                ATTEMPT_ID,
                requestedBy,
                NOW,
                expiresAt,
                null,
                null,
                null);
    }

    private void stubValidStoppedAttempt() {
        when(store.findLatestEnd(PARTICIPANT_ID)).thenReturn(Optional.of(stoppedEnd()));
        when(store.findStart(ATTEMPT_ID))
                .thenReturn(Optional.of(
                        startRow(List.of(new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.NOT_POSSIBLE, null)))));
    }

    @Test
    void create_whenParticipantNotActive_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID))
                .thenReturn(Optional.of(participantWithStatus(ParticipantStatus.OFFBOARDED, false)));

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void create_whenAuthority_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID))
                .thenReturn(Optional.of(participantWithStatus(ParticipantStatus.ACTIVE, true)));

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void create_whenNoLatestEnd_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findLatestEnd(PARTICIPANT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void create_whenLatestEndNotStopped_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findLatestEnd(PARTICIPANT_ID))
                .thenReturn(Optional.of(new AttemptEndRow(
                        ATTEMPT_ID,
                        PARTICIPANT_ID,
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

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void create_whenStoppedChecksContainAFailed_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findLatestEnd(PARTICIPANT_ID)).thenReturn(Optional.of(stoppedEnd()));
        when(store.findStart(ATTEMPT_ID))
                .thenReturn(Optional.of(startRow(List.of(
                        new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.NOT_POSSIBLE, null),
                        new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.FAILED, 2)))));

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void create_whenStoppedChecksHaveNoNotPossible_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findLatestEnd(PARTICIPANT_ID)).thenReturn(Optional.of(stoppedEnd()));
        when(store.findStart(ATTEMPT_ID))
                .thenReturn(Optional.of(
                        startRow(List.of(new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.PASSED, null)))));

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void create_whenAPendingRequestExists_throwsResourceInUse() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        stubValidStoppedAttempt();
        when(store.findPendingForcedRequest(PARTICIPANT_ID))
                .thenReturn(Optional.of(pendingRow("op1", NOW.plusSeconds(3600))));

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_IN_USE));
    }

    @Test
    void create_whenLockHeld_throwsResourceInUse() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        stubValidStoppedAttempt();
        when(store.findPendingForcedRequest(PARTICIPANT_ID)).thenReturn(Optional.empty());
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(true);

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_IN_USE));
    }

    @Test
    void create_whenInsertFails_throwsDependencyUnavailable() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        stubValidStoppedAttempt();
        when(store.findPendingForcedRequest(PARTICIPANT_ID)).thenReturn(Optional.empty());
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(ctx.operatorId()).thenReturn("op1");
        doThrow(new DataAccessException("down") {}).when(store).insertForcedRequest(any());

        assertThatThrownBy(() -> service().create(PARTICIPANT_ID, "a long enough reason to force"))
                .isInstanceOfSatisfying(ProblemException.class, e -> assertThat(e.getType())
                        .isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE));
    }

    @Test
    void create_happyPath_insertsPendingRequest() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        stubValidStoppedAttempt();
        when(store.findPendingForcedRequest(PARTICIPANT_ID)).thenReturn(Optional.empty());
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(ctx.operatorId()).thenReturn("op1");

        ForcedOffboardingRequestResponse response = service().create(PARTICIPANT_ID, "a long enough reason to force");

        assertThat(response.participantId()).isEqualTo(PARTICIPANT_ID);
        assertThat(response.state()).isEqualTo(ForcedRequestState.PENDING);
        assertThat(response.basedOnOffboardingId()).isEqualTo(ATTEMPT_ID);
        assertThat(response.requestedBy()).isEqualTo("op1");
        ArgumentCaptor<ForcedRequestRow> captor = ArgumentCaptor.forClass(ForcedRequestRow.class);
        verify(store).insertForcedRequest(captor.capture());
        assertThat(captor.getValue().state()).isEqualTo(ForcedRequestState.PENDING);
        assertThat(captor.getValue().participantId()).isEqualTo(PARTICIPANT_ID);
    }

    @Test
    void list_whenParticipantUnknown_throwsNotFound() {
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().list(PARTICIPANT_ID, null))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_NOT_FOUND));
    }

    @Test
    void list_filtersByState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        ForcedRequestRow confirmed = new ForcedRequestRow(
                UUID.randomUUID(),
                PARTICIPANT_ID,
                ForcedRequestState.CONFIRMED,
                "a reason for the request",
                ATTEMPT_ID,
                "op1",
                NOW,
                NOW.plusSeconds(3600),
                "op2",
                UUID.randomUUID(),
                null);
        when(store.findForcedRequestsByParticipant(PARTICIPANT_ID))
                .thenReturn(List.of(pendingRow("op1", NOW.plusSeconds(3600)), confirmed));

        ForcedOffboardingRequestListResponse response =
                service().list(PARTICIPANT_ID, Set.of(ForcedRequestState.PENDING));

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).state()).isEqualTo(ForcedRequestState.PENDING);
    }

    @Test
    void list_withNullStates_returnsAll() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        ForcedRequestRow confirmed = new ForcedRequestRow(
                UUID.randomUUID(),
                PARTICIPANT_ID,
                ForcedRequestState.CONFIRMED,
                "a reason for the request",
                ATTEMPT_ID,
                "op1",
                NOW,
                NOW.plusSeconds(3600),
                "op2",
                UUID.randomUUID(),
                null);
        when(store.findForcedRequestsByParticipant(PARTICIPANT_ID))
                .thenReturn(List.of(pendingRow("op1", NOW.plusSeconds(3600)), confirmed));

        ForcedOffboardingRequestListResponse response = service().list(PARTICIPANT_ID, null);

        assertThat(response.items()).hasSize(2);
    }

    @Test
    void cancel_whenRequestNotPending_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        ForcedRequestRow confirmed = new ForcedRequestRow(
                REQUEST_ID,
                PARTICIPANT_ID,
                ForcedRequestState.CONFIRMED,
                "a reason for the request",
                ATTEMPT_ID,
                "op1",
                NOW,
                NOW.plusSeconds(3600),
                "op2",
                UUID.randomUUID(),
                null);
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(confirmed));

        assertThatThrownBy(() -> service().cancel(PARTICIPANT_ID, REQUEST_ID))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void cancel_whenPendingRequestExpired_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(pendingRow("op1", NOW.minusSeconds(1))));

        assertThatThrownBy(() -> service().cancel(PARTICIPANT_ID, REQUEST_ID))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void cancel_happyPath_marksCancelled() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(pendingRow("op1", NOW.plusSeconds(3600))));
        when(ctx.operatorId()).thenReturn("op2");

        ForcedOffboardingRequestResponse response = service().cancel(PARTICIPANT_ID, REQUEST_ID);

        assertThat(response.state()).isEqualTo(ForcedRequestState.CANCELLED);
        assertThat(response.cancelledBy()).isEqualTo("op2");
        verify(store).markForcedRequestCancelled(REQUEST_ID, "op2");
    }

    @Test
    void confirm_whenRequestNotPending_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        ForcedRequestRow confirmed = new ForcedRequestRow(
                REQUEST_ID,
                PARTICIPANT_ID,
                ForcedRequestState.CONFIRMED,
                "a reason for the request",
                ATTEMPT_ID,
                "op1",
                NOW,
                NOW.plusSeconds(3600),
                "op2",
                UUID.randomUUID(),
                null);
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(confirmed));

        assertThatThrownBy(() -> service().confirm(PARTICIPANT_ID, REQUEST_ID))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void confirm_whenSameOperator_throwsSameOperator() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(pendingRow("op1", NOW.plusSeconds(3600))));
        when(ctx.operatorId()).thenReturn("op1");

        assertThatThrownBy(() -> service().confirm(PARTICIPANT_ID, REQUEST_ID))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.SAME_OPERATOR));
    }

    @Test
    void confirm_whenParticipantNotActive_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID))
                .thenReturn(Optional.of(participantWithStatus(ParticipantStatus.OFFBOARDED, false)));
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(pendingRow("op1", NOW.plusSeconds(3600))));
        when(ctx.operatorId()).thenReturn("op2");

        assertThatThrownBy(() -> service().confirm(PARTICIPANT_ID, REQUEST_ID))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void confirm_whenAuthority_throwsInvalidState() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID))
                .thenReturn(Optional.of(participantWithStatus(ParticipantStatus.ACTIVE, true)));
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(pendingRow("op1", NOW.plusSeconds(3600))));
        when(ctx.operatorId()).thenReturn("op2");

        assertThatThrownBy(() -> service().confirm(PARTICIPANT_ID, REQUEST_ID))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.INVALID_STATE));
    }

    @Test
    void confirm_happyPath_runsForcedAttemptAndMarksConfirmed() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(pendingRow("op1", NOW.plusSeconds(3600))));
        when(ctx.operatorId()).thenReturn("op2");
        OffboardingResponse offboardingResponse = Instancio.create(OffboardingResponse.class);
        when(offboarding.runForced(any(), anyString(), any())).thenReturn(offboardingResponse);

        OffboardingResponse response = service().confirm(PARTICIPANT_ID, REQUEST_ID);

        assertThat(response).isSameAs(offboardingResponse);
        verify(store).markForcedRequestConfirmed(eq(REQUEST_ID), eq("op2"), eq(offboardingResponse.id()));
    }

    @Test
    void confirm_whenMarkFails_throwsDependencyUnavailable() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findForcedRequest(REQUEST_ID)).thenReturn(Optional.of(pendingRow("op1", NOW.plusSeconds(3600))));
        when(ctx.operatorId()).thenReturn("op2");
        OffboardingResponse offboardingResponse = Instancio.create(OffboardingResponse.class);
        when(offboarding.runForced(any(), anyString(), any())).thenReturn(offboardingResponse);
        doThrow(new DataAccessException("down") {}).when(store).markForcedRequestConfirmed(any(), anyString(), any());

        assertThatThrownBy(() -> service().confirm(PARTICIPANT_ID, REQUEST_ID))
                .isInstanceOfSatisfying(ProblemException.class, e -> assertThat(e.getType())
                        .isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE));
    }

    @Test
    void confirm_whenRequestBelongsToAnotherParticipant_throwsNotFound() {
        when(clock.now()).thenReturn(NOW);
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(activeParticipant()));
        when(store.findForcedRequest(REQUEST_ID))
                .thenReturn(Optional.of(new ForcedRequestRow(
                        REQUEST_ID,
                        UUID.randomUUID(),
                        ForcedRequestState.PENDING,
                        "a reason for the request",
                        ATTEMPT_ID,
                        "op1",
                        NOW,
                        NOW.plusSeconds(3600),
                        null,
                        null,
                        null)));

        assertThatThrownBy(() -> service().confirm(PARTICIPANT_ID, REQUEST_ID))
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.getType()).isEqualTo(ProblemType.RESOURCE_NOT_FOUND));
        verify(offboarding, never()).runForced(any(), anyString(), any());
    }
}
