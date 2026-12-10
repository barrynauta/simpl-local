package eu.europa.ec.simpl.offboarding.observability;

import java.util.Map;
import org.apache.logging.log4j.message.MapMessage;

/** A structured log event: each member becomes a field of the JSON log line; 'msg' is the message text. */
public class LogEvent extends MapMessage<LogEvent, Object> {
    public LogEvent(String message, Map<String, Object> fields) {
        super(fields.size() + 1);
        with("msg", message);
        fields.forEach((k, v) -> {
            if (v != null) {
                with(k, v);
            }
        });
    }

    @Override
    public String getFormattedMessage() {
        Object msg = get("msg");
        return msg == null ? "" : msg.toString();
    }
}
