package eu.europa.ec.simpl.domebridge.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.domebridge.application.port.AuditLog;
import eu.europa.ec.simpl.domebridge.application.port.DomeCatalogue;
import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.application.port.OfferingRepository;
import eu.europa.ec.simpl.domebridge.application.port.OnboardingRepository;
import eu.europa.ec.simpl.domebridge.application.port.WorkItemRepository;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.Offering;
import eu.europa.ec.simpl.domebridge.domain.OfferingState;
import eu.europa.ec.simpl.domebridge.domain.WorkItem;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionOperations;

/** The last look-up of a lost create, with the deployment values: delays 2, 4 and 8 seconds. */
class PublicationWorkTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final OfferingRepository offerings = mock();
    private final WorkItemRepository workItems = mock();
    private final DomeCatalogue dome = mock();
    private PublicationWork work;

    @BeforeEach
    void setUp() {
        var properties = new DomeProperties(
                List.of(new DomeProperties.Environment("sandbox", URI.create("https://dome.example"), null)),
                List.of(),
                new DomeProperties.ExternalReference("simplExternalReference"),
                new DomeProperties.Search(5000, 1),
                new DomeProperties.Circuit(5, 30),
                new DomeProperties.Publication(5000, List.of(2, 4, 8), 15, 500, 4));
        when(offerings.find("svc-1"))
                .thenReturn(Optional.of(
                        new Offering("svc-1", "1.0", OfferingState.PUBLISHING, "sandbox", null, true, null, 4, NOW)));
        when(workItems.saveProgress(any(), any())).thenReturn(true);
        when(workItems.release(any(), any())).thenReturn(true);
        when(workItems.remove(any())).thenReturn(true);
        work = new PublicationWork(
                offerings,
                mock(OnboardingRepository.class),
                workItems,
                dome,
                mock(DomeAccess.class),
                mock(AuditLog.class),
                TransactionOperations.withoutTransaction(),
                properties,
                Clock.systemUTC());
    }

    private void lookUp(int lookupAttempts, DomeException failure) {
        when(dome.lookUp(any(), eq("svc-1"))).thenThrow(failure);
        work.process(new WorkItem(
                1,
                WorkItem.Kind.PUBLISH,
                "svc-1",
                "{}",
                4,
                lookupAttempts,
                true,
                "no answer",
                false,
                true,
                "p",
                "c",
                "me"));
    }

    private Offering stored() {
        ArgumentCaptor<Offering> stored = ArgumentCaptor.forClass(Offering.class);
        verify(offerings, atLeastOnce()).update(stored.capture());
        return stored.getValue();
    }

    @Test
    @DisplayName("D22: a circuit that stays open longer than the remaining delays ends the work as FAILED")
    void circuitOpenTooLong() {
        lookUp(1, new DomeException.CircuitOpen(15));
        assertThat(stored().state()).isEqualTo(OfferingState.FAILED);
        assertThat(stored().failureReason()).startsWith("no answer;").contains("the circuit is open");
        assertThat(stored().createUncertain()).isTrue();
        verify(workItems, never()).release(any(), any());
    }

    @Test
    @DisplayName("D22, API-X05: a circuit that closes within the remaining delays gives one last look-up")
    void circuitClosesInTime() {
        lookUp(1, new DomeException.CircuitOpen(14));
        ArgumentCaptor<WorkItem> waiting = ArgumentCaptor.forClass(WorkItem.class);
        verify(workItems).release(waiting.capture(), eq(Duration.ofSeconds(14)));
        assertThat(waiting.getValue().lookupAttempts()).isEqualTo(3);
        assertThat(stored().state()).isEqualTo(OfferingState.PUBLISHING);
    }

    @Test
    @DisplayName("D22: after the last look-up nothing waits any more")
    void lastLookUp() {
        lookUp(4, new DomeException.CircuitOpen(1));
        assertThat(stored().state()).isEqualTo(OfferingState.FAILED);
        verify(workItems, never()).release(any(), any());
    }
}
