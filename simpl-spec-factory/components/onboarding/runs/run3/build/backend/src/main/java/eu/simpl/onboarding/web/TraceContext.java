package eu.simpl.onboarding.web;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.slf4j.MDC;

/** W3C trace context (D30): the trace id lives in the MDC key traceId and goes out in a traceparent header. */
public final class TraceContext {

    public static final String MDC_KEY = "traceId";
    private static final Pattern TRACEPARENT = Pattern.compile("^00-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})$");
    private static final String ZERO_TRACE = "0".repeat(32);
    private static final SecureRandom RANDOM = new SecureRandom();

    private TraceContext() {}

    /** The trace id of a valid incoming traceparent header, or a new one. */
    public static String traceIdFrom(String traceparent) {
        if (traceparent != null) {
            var m = TRACEPARENT.matcher(traceparent.trim());
            if (m.matches() && !ZERO_TRACE.equals(m.group(1)) && !"0000000000000000".equals(m.group(2))) {
                return m.group(1);
            }
        }
        return newTraceId();
    }

    public static String newTraceId() {
        return randomHex(16);
    }

    /** Starts a trace for work that has no caller (jobs, workers). */
    public static void startNew() {
        MDC.put(MDC_KEY, newTraceId());
    }

    public static String current() {
        String id = MDC.get(MDC_KEY);
        return id != null ? id : newTraceId();
    }

    /** The traceparent header for an outgoing call: the current trace id with a new span id. */
    public static String outgoingTraceparent() {
        return "00-" + current() + "-" + randomHex(8) + "-01";
    }

    private static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
