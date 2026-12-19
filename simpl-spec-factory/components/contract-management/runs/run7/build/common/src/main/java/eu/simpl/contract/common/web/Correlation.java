package eu.simpl.contract.common.web;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;

/** Correlation id (E7) and W3C trace context (Q7) of the current flow, kept in the MDC. */
public final class Correlation {
    public static final String HEADER = "X-Correlation-Id";
    public static final String TRACEPARENT = "traceparent";
    public static final String MDC_KEY = "correlationId";
    public static final String MDC_TRACE = "traceId";
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9-]{1,64}$");
    private static final Pattern TRACE = Pattern.compile("^00-([0-9a-f]{32})-[0-9a-f]{16}-[0-9a-f]{2}$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private Correlation() {}

    /** Takes the given id when it is valid, otherwise a new UUID. */
    public static String accept(String candidate) {
        if (candidate != null && VALID.matcher(candidate).matches()) {
            return candidate;
        }
        return UUID.randomUUID().toString();
    }

    /** Takes the trace id of a valid traceparent header, otherwise a new one. */
    public static String traceIdOf(String traceparent) {
        if (traceparent != null) {
            var m = TRACE.matcher(traceparent);
            if (m.matches() && !m.group(1).equals("0".repeat(32))) {
                return m.group(1);
            }
        }
        return randomHex(16);
    }

    public static String current() {
        String id = MDC.get(MDC_KEY);
        return id == null ? UUID.randomUUID().toString() : id;
    }

    /** The trace id of the current flow, or null outside a flow. */
    public static String currentTraceId() {
        return MDC.get(MDC_TRACE);
    }

    /** A traceparent for an outgoing call: the flow's trace id and a new span id. */
    public static String outgoingTraceparent() {
        String trace = MDC.get(MDC_TRACE);
        if (trace == null) {
            trace = randomHex(16);
        }
        return "00-" + trace + "-" + randomHex(8) + "-01";
    }

    public static void set(String correlationId, String traceId) {
        MDC.put(MDC_KEY, correlationId);
        MDC.put(MDC_TRACE, traceId == null ? randomHex(16) : traceId);
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
        MDC.remove(MDC_TRACE);
    }

    static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
