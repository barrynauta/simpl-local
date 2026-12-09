package eu.simpl.onboarding.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import java.time.Instant;
import org.slf4j.event.KeyValuePair;
import org.springframework.boot.json.JsonWriter;
import org.springframework.boot.logging.structured.StructuredLogFormatter;

/**
 * One JSON object per log line (D29, D56 settled: logger name under the key 'logger').
 * Key-value pairs of an event (business log records) become members of the line, never an escaped string.
 */
public class JsonLineFormatter implements StructuredLogFormatter<ILoggingEvent> {

    private final JsonWriter<ILoggingEvent> writer = JsonWriter.<ILoggingEvent>of(members -> {
        members.add("timestamp", e -> Instant.ofEpochMilli(e.getTimeStamp()).toString());
        members.add("level", e -> e.getLevel().toString());
        members.add("logger", ILoggingEvent::getLoggerName);
        members.add("thread", ILoggingEvent::getThreadName);
        members.add("message", ILoggingEvent::getFormattedMessage);
        members.add("traceId", e -> e.getMDCPropertyMap().get(TraceContext.TRACE_ID)).whenNotNull();
        members.add("spanId", e -> e.getMDCPropertyMap().get(TraceContext.SPAN_ID)).whenNotNull();
        members.add().usingPairs((event, pairs) -> {
            if (event.getKeyValuePairs() != null) {
                for (KeyValuePair kv : event.getKeyValuePairs()) {
                    if (kv.value != null) {
                        pairs.accept(kv.key, kv.value);
                    }
                }
            }
        });
        members.add("stack_trace", e -> stack(e.getThrowableProxy())).whenNotNull();
    }).withNewLineAtEnd();

    private static String stack(IThrowableProxy proxy) {
        return proxy == null ? null : ThrowableProxyUtil.asString(proxy);
    }

    @Override
    public String format(ILoggingEvent event) {
        return writer.writeToString(event);
    }
}
