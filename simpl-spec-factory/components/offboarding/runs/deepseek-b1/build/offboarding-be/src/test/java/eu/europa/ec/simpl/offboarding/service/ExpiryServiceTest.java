package eu.europa.ec.simpl.offboarding.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;

@ExtendWith(MockitoExtension.class)
class ExpiryServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    private OffboardingStore store;

    @Mock
    private DomainClock clock;

    @Mock
    private Metrics metrics;

    private ExpiryService service() {
        return new ExpiryService(store, clock, metrics);
    }

    @Test
    void expire_countsEachExpiredRequest() {
        when(clock.now()).thenReturn(NOW);
        when(store.expireForcedRequests(NOW)).thenReturn(List.of(UUID.randomUUID(), UUID.randomUUID()));

        service().expire();

        verify(metrics).jobRun("expiry");
        verify(metrics, times(2)).jobItem("expiry");
        verify(metrics, never()).jobFailure(anyString());
    }

    @Test
    void expire_whenNoExpiredRequests_countsNothing() {
        when(clock.now()).thenReturn(NOW);
        when(store.expireForcedRequests(NOW)).thenReturn(List.of());

        service().expire();

        verify(metrics).jobRun("expiry");
        verify(metrics, never()).jobItem(anyString());
        verify(metrics, never()).jobFailure(anyString());
    }

    @Test
    void expire_whenStoreDown_marksJobFailure() {
        when(clock.now()).thenReturn(NOW);
        when(store.expireForcedRequests(NOW)).thenThrow(new DataAccessException("down") {});

        service().expire();

        verify(metrics).jobRun("expiry");
        verify(metrics).jobFailure("expiry");
        verify(metrics, never()).jobItem(anyString());
    }
}
