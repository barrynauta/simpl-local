package eu.europa.ec.simpl.offboarding.client;

import java.security.SecureRandom;
import java.util.HexFormat;
import org.slf4j.MDC;

/** The headers every neighbour and agent call carries: X-Correlation-Id (D127) and traceparent (D139). */
public final class TraceHeaders {
    public static final String CORRELATION_ID = "X-Correlation-Id";
    public static final String TRACEPARENT = "traceparent";
    private static final SecureRandom RANDOM = new SecureRandom();

    private TraceHeaders() {}

    public static String correlationId() {
        return MDC.get("correlationId");
    }

    /** A W3C traceparent for an outgoing call: the current trace id and a new span id. */
    public static String traceparent() {
        String traceId = MDC.get("traceId");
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
