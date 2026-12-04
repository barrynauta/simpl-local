package eu.simpl.onboarding.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.event.KeyValuePair;
import org.springframework.boot.json.JsonWriter;
import org.springframework.boot.logging.structured.StructuredLogFormatter;

/**
 * One JSON object per log line (decisions D29, D30, Q8): ISO 8601 UTC timestamp, level, logger, message, traceId and
 * spanId from the tracing context, every key-value pair of the event, and the stack trace when an exception is logged.
 * Uses the framework's JSON writer and structured logging extension point (REUSE-02, REUSE-09).
 */
public class JsonLineFormatter implements StructuredLogFormatter<ILoggingEvent> {

    private final JsonWriter<Object> writer = JsonWriter.standard();

    @Override
    public String format(ILoggingEvent event) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("timestamp", Instant.ofEpochMilli(event.getTimeStamp()).toString());
        line.put("level", event.getLevel().toString());
        line.put("logger", event.getLoggerName());
        line.put("thread", event.getThreadName());
        line.put("message", event.getFormattedMessage());
        Map<String, String> mdc = event.getMDCPropertyMap();
        putIfPresent(line, "traceId", mdc.get("traceId"));
        putIfPresent(line, "spanId", mdc.get("spanId"));
        if (event.getKeyValuePairs() != null) {
            for (KeyValuePair pair : event.getKeyValuePairs()) {
                if (pair.value != null) {
                    line.put(pair.key, String.valueOf(pair.value));
                }
            }
        }
        IThrowableProxy throwable = event.getThrowableProxy();
        if (throwable != null) {
            line.put("stackTrace", ThrowableProxyUtil.asString(throwable));
        }
        return writer.writeToString(line) + "\n";
    }

    private static void putIfPresent(Map<String, Object> line, String key, String value) {
        if (value != null && !value.isEmpty()) {
            line.put(key, value);
        }
    }
}
