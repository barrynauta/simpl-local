package eu.europa.ec.simpl.offboarding.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RetentionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    private DomainClock clock;

    @Mock
    private Metrics metrics;

    private final OffboardingProperties props = new OffboardingProperties();

    private RetentionService service() {
        return new RetentionService(props, clock, metrics);
    }

    @Test
    void purge_whenRetentionUrlNull_skips() {
        props.setRetentionJdbcUrl(null);

        service().purge();

        verify(metrics).jobRun("retention");
        verify(metrics, never()).jobFailure(anyString());
        verify(metrics, never()).jobItem(anyString());
    }

    @Test
    void purge_whenRetentionUrlBlank_skips() {
        props.setRetentionJdbcUrl("   ");

        service().purge();

        verify(metrics).jobRun("retention");
        verify(metrics, never()).jobFailure(anyString());
        verify(metrics, never()).jobItem(anyString());
    }

    @Test
    void purge_whenQueryFails_marksJobFailure() {
        props.setRetentionJdbcUrl("jdbc:invalid:no-such-driver");
        when(clock.now()).thenReturn(NOW);

        service().purge();

        verify(metrics).jobRun("retention");
        verify(metrics).jobFailure("retention");
        verify(metrics, never()).jobItem(anyString());
    }
}
