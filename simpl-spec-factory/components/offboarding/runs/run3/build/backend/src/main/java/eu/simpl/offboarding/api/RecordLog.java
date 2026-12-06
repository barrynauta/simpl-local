package eu.simpl.offboarding.api;

import eu.simpl.offboarding.store.Attempt;
import net.logstash.logback.marker.Markers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/** m27, A26: the full attempt record in the log line, as a nested object under 'offboarding'. */
@Component
public class RecordLog {
    private static final Logger LOG = LoggerFactory.getLogger(RecordLog.class);
    private final Json json;

    public RecordLog(Json json) {
        this.json = json;
    }

    public Attempt log(Attempt a) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("offboarding", json.attemptMap(a));
        String text = "ANOTHER_ATTEMPT_COMPLETED".equals(a.interruptionReason())
                ? "Off-boarding attempt recorded: another attempt completed first" : "Off-boarding attempt recorded";
        LOG.info(Markers.appendEntries(fields), text);
        return a;
    }
}
