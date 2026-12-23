package eu.europa.ec.simpl.domebridge.support;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.MDC;

/** The W3C trace of the current work: its trace id is the correlationId in logs and problem bodies (D31). */
public final class TraceContext {

    public static final String HEADER = "traceparent";
    private static final String MDC_KEY = "correlationId";
    private static final Pattern TRACEPARENT =
            Pattern.compile("(?!ff)[0-9a-f]{2}-(?!0{32})([0-9a-f]{32})-(?!0{16})[0-9a-f]{16}-[0-9a-f]{2}(-.*)?");

    private TraceContext() {}

    /** Continues the trace of the caller, or starts a new one when the header is missing or not valid. */
    public static String open(String traceparent) {
        Matcher matcher = TRACEPARENT.matcher(traceparent == null ? "" : traceparent.trim());
        String correlationId = matcher.matches() ? matcher.group(1) : newTraceId();
        MDC.put(MDC_KEY, correlationId);
        return correlationId;
    }

    /** Continues the trace a stored work item belongs to. */
    public static void resume(String correlationId) {
        MDC.put(MDC_KEY, correlationId);
    }

    public static void close() {
        MDC.remove(MDC_KEY);
    }

    /** The current correlation id; work without one gets a new trace. */
    public static String correlationId() {
        String current = MDC.get(MDC_KEY);
        return current == null ? open(null) : current;
    }

    /** The header for an outgoing call: the same trace, a new parent id. */
    public static String outgoing() {
        return "00-" + correlationId() + "-" + hex(randomId()) + "-01";
    }

    private static String newTraceId() {
        return hex(randomId()) + hex(randomId());
    }

    private static long randomId() {
        return ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
    }

    private static String hex(long value) {
        return String.format(Locale.ROOT, "%016x", value);
    }
}
