package eu.simpl.offboarding.service;

import eu.simpl.offboarding.store.Records.Attempt;
import java.util.Map;
import net.logstash.logback.marker.Markers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * The structured log line of a recorded attempt (AD-12, m27, A26): the full record as a nested JSON object under
 * the member 'offboarding', every member its own field. The record holds no e-mail address and no token (AC14).
 */
@Component
public class AttemptLog {

    private static final Logger LOG = LoggerFactory.getLogger("offboarding.attempt");

    public void recorded(Attempt attempt) {
        Map<String, Object> record = Views.attempt(attempt);
        String note = attempt.end().interruptionReason() != null ? " (another attempt completed first)" : "";
        LOG.info(Markers.append("offboarding", record), "off-boarding attempt recorded: {}{}",
                attempt.end().result(), note);
    }
}
