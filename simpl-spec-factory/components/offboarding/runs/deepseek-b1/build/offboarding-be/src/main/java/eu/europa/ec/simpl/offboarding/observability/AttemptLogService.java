package eu.europa.ec.simpl.offboarding.observability;

import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.apache.logging.log4j.message.StringMapMessage;
import org.springframework.stereotype.Component;

/**
 * Writes the full attempt record to the structured log as a nested JSON object under the member
 * {@code offboarding} with every member of the record as its own field, never as a serialised
 * string (AD-12, m27, A26, AC15). The {@code OFFBOARDING} marker routes the line to the attempt
 * template in {@code log4j2-offboarding.xml}.
 */
@Component
public class AttemptLogService {

    static final Marker OFFBOARDING = MarkerManager.getMarker("OFFBOARDING");

    private static final Logger log = LogManager.getLogger("offboarding.attempt");

    public void logAttempt(Map<String, Object> record) {
        Object id = record.get("id");
        Object participant = record.get("participant");
        Object result = record.get("result");
        String participantId =
                participant instanceof Map<?, ?> m ? String.valueOf(m.get("id")) : String.valueOf(participant);
        String message = "Off-boarding attempt " + id + " for participant " + participantId + " ended " + result;
        StringMapMessage structured = new StringMapMessage();
        structured.with("message", message);
        structured.with("offboarding", record);
        log.info(OFFBOARDING, structured);
    }
}
