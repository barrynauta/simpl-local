package eu.europa.ec.simpl.offboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantStatusRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.AttemptLogService;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.store.AttemptEndRow;
import eu.europa.ec.simpl.offboarding.store.AttemptStartRow;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;

@ExtendWith(MockitoExtension.class)
class RecoveryServiceTest {

    private static final UUID PARTICIPANT_ID = UUID.randomUUID();
    private static final UUID ATTEMPT_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    private OffboardingStore store;

    @Mock
    private IdentityProviderClient idp;

    @Mock
    private DomainClock clock;

    @Mock
    private EmailRenderer email;

    @Mock
    private Metrics metrics;

    @Mock
    private AttemptLogService attemptLog;

    private final OffboardingProperties props = new OffboardingProperties();

    private RecoveryService service() {
        return new RecoveryService(store, idp, clock, props, email, metrics, attemptLog);
    }

    private static AttemptStartRow start(ForcedRequestSummary forcedRequest) {
        return new AttemptStartRow(ATTEMPT_ID, PARTICIPANT_ID, "op1", NOW, "reason", List.of(), forcedRequest);
    }

    private static AttemptStartRow start() {
        return start(null);
    }

    private static ParticipantRecord participant() {
        return new ParticipantRecord(
                PARTICIPANT_ID, "Org", "a@example.com", false, ParticipantStatus.ACTIVE, List.of(), List.of());
    }

    @Test
    void recover_whenNoOpenStarts_returns() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of());

        service().recover();

        verify(metrics).jobRun("recovery");
        verify(metrics, never()).jobFailure(anyString());
        verify(metrics, never()).jobItem(anyString());
    }

    @Test
    void recover_whenStoreDown_marksJobFailure() {
        when(store.findOpenStarts(0, 100)).thenThrow(new DataAccessException("down") {});

        service().recover();

        verify(metrics).jobFailure("recovery");
    }

    @Test
    void recover_whenLockHeld_skipsTheStart() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of(start()));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(true);

        service().recover();

        verify(store, never()).voidStart(any());
        verify(metrics, never()).jobItem(anyString());
    }

    @Test
    void recover_whenLockReadFails_marksJobFailureAndContinues() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of(start()));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenThrow(new DataAccessException("down") {});

        service().recover();

        verify(metrics).jobFailure("recovery");
        verify(store, never()).voidStart(any());
    }

    @Test
    void recover_whenParticipantStillActive_voidsTheStart() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of(start()));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(idp.getParticipantStatus(PARTICIPANT_ID))
                .thenReturn(Optional.of(new ParticipantStatusRecord(PARTICIPANT_ID, ParticipantStatus.ACTIVE)));

        service().recover();

        ArgumentCaptor<AttemptEndRow> captor = ArgumentCaptor.forClass(AttemptEndRow.class);
        verify(store).voidStart(captor.capture());
        assertThat(captor.getValue().voided()).isTrue();
        assertThat(captor.getValue().participantStatus()).isEqualTo(ParticipantStatus.ACTIVE);
        verify(metrics).jobItem("recovery");
    }

    @Test
    void recover_whenStatusReadFails_marksJobFailure() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of(start()));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(idp.getParticipantStatus(PARTICIPANT_ID))
                .thenThrow(new NeighbourCallException(503, "down", new RuntimeException()));

        service().recover();

        verify(metrics).jobFailure("recovery");
        verify(store, never()).voidStart(any());
    }

    @Test
    void recover_whenOffboardedWithoutForcedRequest_recordsCompleted() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of(start()));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(idp.getParticipantStatus(PARTICIPANT_ID))
                .thenReturn(Optional.of(new ParticipantStatusRecord(PARTICIPANT_ID, ParticipantStatus.OFFBOARDED)));
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(participant()));
        when(email.subject(anyString(), anyString())).thenReturn("subject");
        when(email.body(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn("body");

        service().recover();

        ArgumentCaptor<AttemptEndRow> captor = ArgumentCaptor.forClass(AttemptEndRow.class);
        verify(store).writeEndAndRelease(captor.capture(), eq(ATTEMPT_ID), eq("subject"), eq("body"), eq(true));
        assertThat(captor.getValue().result()).isEqualTo(OffboardingResult.COMPLETED);
        assertThat(captor.getValue().participantStatus()).isEqualTo(ParticipantStatus.OFFBOARDED);
        verify(metrics).jobItem("recovery");
    }

    @Test
    void recover_whenOffboardedWithForcedRequest_recordsForced() {
        when(store.findOpenStarts(0, 100))
                .thenReturn(List.of(start(new ForcedRequestSummary(UUID.randomUUID(), "op1", "op2", "reason"))));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(idp.getParticipantStatus(PARTICIPANT_ID))
                .thenReturn(Optional.of(new ParticipantStatusRecord(PARTICIPANT_ID, ParticipantStatus.OFFBOARDED)));
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(participant()));
        when(email.subject(anyString(), anyString())).thenReturn("subject");
        when(email.body(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn("body");

        service().recover();

        ArgumentCaptor<AttemptEndRow> captor = ArgumentCaptor.forClass(AttemptEndRow.class);
        verify(store).writeEndAndRelease(captor.capture(), eq(ATTEMPT_ID), eq("subject"), eq("body"), eq(true));
        assertThat(captor.getValue().result()).isEqualTo(OffboardingResult.FORCED);
    }

    @Test
    void recover_whenOffboarding_recordsInterruptedWithoutEmail() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of(start()));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(idp.getParticipantStatus(PARTICIPANT_ID))
                .thenReturn(Optional.of(new ParticipantStatusRecord(PARTICIPANT_ID, ParticipantStatus.OFFBOARDING)));

        service().recover();

        ArgumentCaptor<AttemptEndRow> captor = ArgumentCaptor.forClass(AttemptEndRow.class);
        verify(store).writeEndAndRelease(captor.capture(), eq(ATTEMPT_ID), eq(null), eq(null), eq(false));
        assertThat(captor.getValue().result()).isEqualTo(OffboardingResult.INTERRUPTED);
        assertThat(captor.getValue().participantStatus()).isEqualTo(ParticipantStatus.OFFBOARDING);
        verify(email, never()).subject(anyString(), anyString());
        verify(metrics).jobItem("recovery");
    }

    @Test
    void recover_whenOffboarding_logsTheAttemptRecordAsRecovered() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of(start()));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(idp.getParticipantStatus(PARTICIPANT_ID))
                .thenReturn(Optional.of(new ParticipantStatusRecord(PARTICIPANT_ID, ParticipantStatus.OFFBOARDING)));

        service().recover();

        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(attemptLog).logAttempt(captor.capture());
        Map<String, Object> record = captor.getValue();
        assertThat(record.get("recovered")).isEqualTo(true);
        assertThat(record.get("result")).isEqualTo("INTERRUPTED");
        assertThat(record.get("participant")).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) record.get("participant")).get("id")).isEqualTo(PARTICIPANT_ID.toString());
    }

    @Test
    void recover_whenWriteEndFails_marksJobFailure() {
        when(store.findOpenStarts(0, 100)).thenReturn(List.of(start()));
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(false);
        when(idp.getParticipantStatus(PARTICIPANT_ID))
                .thenReturn(Optional.of(new ParticipantStatusRecord(PARTICIPANT_ID, ParticipantStatus.OFFBOARDED)));
        when(idp.getParticipant(PARTICIPANT_ID)).thenReturn(Optional.of(participant()));
        when(email.subject(anyString(), anyString())).thenReturn("subject");
        when(email.body(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn("body");
        doThrow(new DataAccessException("down") {})
                .when(store)
                .writeEndAndRelease(any(), any(), any(), any(), anyBoolean());

        service().recover();

        verify(metrics).jobFailure("recovery");
    }

    @Test
    void recover_whenPageFull_advancesToNextPage() {
        List<AttemptStartRow> page =
                IntStream.range(0, 100).mapToObj(i -> start()).toList();
        when(store.findOpenStarts(0, 100)).thenReturn(page);
        when(store.findOpenStarts(100, 100)).thenReturn(List.of());
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenReturn(true);

        service().recover();

        verify(store).findOpenStarts(100, 100);
    }

    @Test
    void recover_whenPageFullOfFailingStarts_doesNotBlockTheNextPage() {
        List<AttemptStartRow> page =
                IntStream.range(0, 100).mapToObj(i -> start()).toList();
        when(store.findOpenStarts(0, 100)).thenReturn(page);
        when(store.findOpenStarts(100, 100)).thenReturn(List.of());
        when(clock.now()).thenReturn(NOW);
        when(store.isLockHeld(PARTICIPANT_ID, NOW)).thenThrow(new DataAccessException("down") {});

        service().recover();

        verify(store).findOpenStarts(100, 100);
        verify(metrics, times(100)).jobFailure("recovery");
    }
}
