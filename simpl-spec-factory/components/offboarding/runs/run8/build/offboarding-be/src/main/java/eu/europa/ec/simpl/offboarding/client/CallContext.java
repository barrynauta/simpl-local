package eu.europa.ec.simpl.offboarding.client;

import java.security.SecureRandom;
import java.util.HexFormat;
import org.apache.logging.log4j.ThreadContext;

/** Correlation id and W3C trace context of the current call, carried on every outgoing call (D127, D139). */
public final class CallContext {

    public static final String CORRELATION_ID = "correlationId";
    public static final String TRACE_ID = "traceId";
    public static final String SPAN_ID = "spanId";
    public static final String CORRELATION_HEADER = "X-Correlation-Id";
    public static final String TRACEPARENT_HEADER = "traceparent";

    private static final SecureRandom RANDOM = new SecureRandom();

    private CallContext() {}

    public static String correlationId() {
        return ThreadContext.get(CORRELATION_ID);
    }

    /** A traceparent for an outgoing call: same trace, new span. */
    public static String outgoingTraceparent() {
        String traceId = ThreadContext.get(TRACE_ID);
        if (traceId == null) {
            traceId = randomHex(16);
        }
        return "00-" + traceId + "-" + randomHex(8) + "-01";
    }

    public static String randomHex(int bytes) {
        byte[] value = new byte[bytes];
        RANDOM.nextBytes(value);
        return HexFormat.of().formatHex(value);
    }
}
