package eu.simpl.onboarding.logging;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.MDC;

/** W3C trace context (D30, project rule API-75): one trace id per call, in every log line and outgoing call. */
public final class TraceContext {

    public static final String TRACE_ID = "traceId";
    public static final String SPAN_ID = "spanId";
    private static final Pattern TRACEPARENT =
            Pattern.compile("^00-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private TraceContext() {
    }

    /** Starts a context from an incoming traceparent header, or a new one when it is absent or invalid. */
    public static void start(String traceparent) {
        String traceId = null;
        if (traceparent != null) {
            var m = TRACEPARENT.matcher(traceparent.trim());
            if (m.matches() && !m.group(1).equals("0".repeat(32))) {
                traceId = m.group(1);
            }
        }
        MDC.put(TRACE_ID, traceId != null ? traceId : randomHex(16));
        MDC.put(SPAN_ID, randomHex(8));
    }

    public static void startNew() {
        start(null);
    }

    public static void clear() {
        MDC.remove(TRACE_ID);
        MDC.remove(SPAN_ID);
    }

    public static String currentTraceId() {
        return MDC.get(TRACE_ID);
    }

    /** The traceparent to send on an outgoing call: same trace id, new span id. */
    public static String outgoingTraceparent() {
        String traceId = currentTraceId();
        if (traceId == null) {
            traceId = randomHex(16);
        }
        return "00-" + traceId + "-" + randomHex(8) + "-01";
    }

    /** Wraps a task so it runs with the caller's MDC (trace id) on another thread. */
    public static Runnable wrap(Runnable task) {
        Map<String, String> ctx = MDC.getCopyOfContextMap();
        return () -> {
            Map<String, String> previous = MDC.getCopyOfContextMap();
            if (ctx != null) {
                MDC.setContextMap(ctx);
            }
            try {
                task.run();
            } finally {
                if (previous != null) {
                    MDC.setContextMap(previous);
                } else {
                    MDC.clear();
                }
            }
        };
    }

    static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
