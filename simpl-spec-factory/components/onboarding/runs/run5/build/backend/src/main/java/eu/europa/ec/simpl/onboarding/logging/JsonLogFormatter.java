package eu.europa.ec.simpl.onboarding.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.event.KeyValuePair;
import org.springframework.boot.logging.structured.StructuredLogFormatter;
import tools.jackson.databind.json.JsonMapper;

/**
 * One JSON object per log line (D29, D56): timestamp, level, logger (also as logger_name), thread, message, traceId and
 * spanId from the MDC (D30), and every key-value pair of the event as its own member.
 */
public class JsonLogFormatter implements StructuredLogFormatter<ILoggingEvent> {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    @Override
    public String format(ILoggingEvent event) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("timestamp", Instant.ofEpochMilli(event.getTimeStamp()).toString());
        out.put("level", event.getLevel().toString());
        out.put("logger", event.getLoggerName());
        out.put("logger_name", event.getLoggerName());
        out.put("thread", event.getThreadName());
        out.put("message", event.getFormattedMessage());
        Map<String, String> mdc = event.getMDCPropertyMap();
        if (mdc != null) {
            mdc.forEach((k, v) -> {
                if (v != null && !v.isEmpty()) {
                    out.put(k, v);
                }
            });
        }
        if (event.getKeyValuePairs() != null) {
            for (KeyValuePair kv : event.getKeyValuePairs()) {
                if (kv.value != null) {
                    out.put(kv.key, kv.value);
                }
            }
        }
        IThrowableProxy error = event.getThrowableProxy();
        if (error != null) {
            out.put("exception", ThrowableProxyUtil.asString(error));
        }
        return MAPPER.writeValueAsString(out) + "\n";
    }
}
