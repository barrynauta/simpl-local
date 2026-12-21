package eu.simpl.contract.common;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.event.KeyValuePair;
import org.springframework.boot.logging.structured.StructuredLogFormatter;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * One JSON object per log line (NFR logging). MDC values and event key-values become top-level fields; a key-value
 * wins over an MDC entry with the same name, so a field never appears twice (a duplicate makes the logstash writer
 * drop the whole line).
 */
public class JsonLogFormatter implements StructuredLogFormatter<ILoggingEvent> {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();
    private static final int MAX_STACK = 16_384;

    @Override
    public String format(ILoggingEvent event) {
        return MAPPER.writeValueAsString(fields(event)) + "\n";
    }

    static Map<String, Object> fields(ILoggingEvent event) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("@timestamp", Times.format(Instant.ofEpochMilli(event.getTimeStamp())));
        line.put("level", event.getLevel().toString());
        line.put("logger_name", event.getLoggerName());
        line.put("thread_name", event.getThreadName());
        line.put("message", event.getFormattedMessage());
        if (event.getMDCPropertyMap() != null) {
            event.getMDCPropertyMap().forEach(line::putIfAbsent);
        }
        if (event.getKeyValuePairs() != null) {
            for (KeyValuePair pair : event.getKeyValuePairs()) {
                Object value = pair.value;
                if (value == null) {
                    line.remove(pair.key);
                    continue;
                }
                line.put(
                        pair.key,
                        value == null || value instanceof Number || value instanceof Boolean
                                ? value
                                : String.valueOf(value));
            }
        }
        IThrowableProxy throwable = event.getThrowableProxy();
        if (throwable != null) {
            line.put("error_class", throwable.getClassName());
            String stack = ThrowableProxyUtil.asString(throwable);
            line.put("stack_trace", stack.length() > MAX_STACK ? stack.substring(0, MAX_STACK) : stack);
        }
        return line;
    }
}
