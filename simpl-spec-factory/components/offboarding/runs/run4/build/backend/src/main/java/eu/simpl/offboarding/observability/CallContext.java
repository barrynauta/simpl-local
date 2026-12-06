package eu.simpl.offboarding.observability;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;

/**
 * Correlation id (D127) and W3C trace context (D139) of the current call or job run, kept in the MDC so every
 * log line carries correlationId, traceId and spanId, and passed on to neighbours, agents and Kafka.
 */
public final class CallContext {

    public static final String CORRELATION_HEADER = "X-Correlation-Id";
    public static final String TRACEPARENT = "traceparent";
    private static final Pattern CORRELATION = Pattern.compile("^[A-Za-z0-9-]{1,64}$");
    private static final Pattern TRACE = Pattern.compile("^00-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private CallContext() {
    }

    /** Starts a context from incoming headers (null for a job run). */
    public static void start(String correlationHeader, String traceparentHeader) {
        String correlationId = correlationHeader != null && CORRELATION.matcher(correlationHeader).matches()
                ? correlationHeader : UUID.randomUUID().toString();
        String traceId = null;
        if (traceparentHeader != null) {
            var m = TRACE.matcher(traceparentHeader.trim());
            if (m.matches() && !m.group(1).equals("0".repeat(32))) {
                traceId = m.group(1);
            }
        }
        MDC.put("correlationId", correlationId);
        MDC.put("traceId", traceId != null ? traceId : hex(16));
        MDC.put("spanId", hex(8));
    }

    public static void clear() {
        MDC.remove("correlationId");
        MDC.remove("traceId");
        MDC.remove("spanId");
    }

    public static String correlationId() {
        String id = MDC.get("correlationId");
        return id != null ? id : "none";
    }

    /** A traceparent for an outgoing call: same trace, new span. */
    public static String outgoingTraceparent() {
        String traceId = MDC.get("traceId");
        return "00-" + (traceId != null ? traceId : hex(16)) + "-" + hex(8) + "-01";
    }

    /** Captures the context for a worker thread. */
    public static Snapshot snapshot() {
        return new Snapshot(MDC.get("correlationId"), MDC.get("traceId"), MDC.get("spanId"));
    }

    /** A copy of the context for another thread. */
    public record Snapshot(String correlationId, String traceId, String spanId) {
        public void apply() {
            if (correlationId != null) {
                MDC.put("correlationId", correlationId);
                MDC.put("traceId", traceId);
                MDC.put("spanId", spanId);
            }
        }

        public Runnable wrap(Runnable task) {
            return () -> {
                apply();
                try {
                    task.run();
                } finally {
                    clear();
                }
            };
        }
    }

    private static String hex(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
