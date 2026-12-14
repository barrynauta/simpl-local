package eu.europa.ec.simpl.offboarding.observability;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

class TraceContextTest {

    @Test
    void startJobPopulatesMdcAndBuildsW3cTraceparent() {
        TraceContext.JobScope scope = TraceContext.startJob();
        assertThat(scope.correlationId()).isNotBlank();
        assertThat(scope.traceparent()).matches("00-[0-9a-f]{32}-[0-9a-f]{16}-01");
        assertThat(MDC.get("correlationId")).isEqualTo(scope.correlationId());
        assertThat(MDC.get("traceId")).matches("[0-9a-f]{32}");
        assertThat(MDC.get("spanId")).matches("[0-9a-f]{16}");
        scope.close();
    }

    @Test
    void closeRemovesMdcKeys() {
        TraceContext.JobScope scope = TraceContext.startJob();
        scope.close();
        assertThat(MDC.get("correlationId")).isNull();
        assertThat(MDC.get("traceId")).isNull();
        assertThat(MDC.get("spanId")).isNull();
    }
}
