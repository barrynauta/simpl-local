package eu.europa.ec.simpl.offboarding.service;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.message.MapMessage;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** The attempt record as a nested JSON object under 'offboarding' in the log line (m27, A26, REG-002). */
@Component
public class AttemptLog {
    private static final Logger LOG = LogManager.getLogger("offboarding.attempts");
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final MeterRegistry registry;

    public AttemptLog(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recorded(OffboardingView view, String correlationId, String note) {
        Map<String, Object> record = JSON.convertValue(view, new TypeReference<Map<String, Object>>() {});
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("event", "attempt.recorded");
        m.put("offboarding", record);
        if (correlationId != null) {
            m.put("correlationId", correlationId);
        }
        if (note != null) {
            m.put("note", note);
        }
        LOG.info(new MapMessage<>(m));
        registry.counter("offboarding_attempts_total", "result", String.valueOf(view.result()))
                .increment();
    }
}
