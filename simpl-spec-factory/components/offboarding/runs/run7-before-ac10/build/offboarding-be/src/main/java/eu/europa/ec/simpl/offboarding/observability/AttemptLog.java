package eu.europa.ec.simpl.offboarding.observability;

import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import tools.jackson.databind.json.JsonMapper;

/** One structured log line per attempt with the record nested under 'offboarding' (A26, m27, Q108). */
public class AttemptLog {
    private static final Logger LOG = LogManager.getLogger(AttemptLog.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final MeterRegistry registry;

    public AttemptLog(MeterRegistry registry) {
        this.registry = registry;
    }

    @SuppressWarnings("unchecked")
    public void attempt(OffboardingRecord record) {
        Map<String, Object> fields = JSON.convertValue(record, Map.class);
        LOG.info(new LogEvent(
                "off-boarding attempt " + record.id() + " ended " + record.result(),
                Map.of(
                        "event",
                        "offboardingAttempt",
                        "participantId",
                        record.participant().id().toString(),
                        "offboarding",
                        fields)));
        registry.counter("offboarding_attempts_total", "result", record.result().name())
                .increment();
    }
}
