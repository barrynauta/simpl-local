package eu.europa.ec.simpl.offboarding.observability;

import java.security.SecureRandom;
import java.util.UUID;
import org.slf4j.MDC;

/**
 * A fresh correlation id and W3C trace context for a scheduled job run (D127, D139). Puts the three
 * log fields in the MDC and clears them on close, so every log line of the run carries them.
 */
public final class TraceContext {

    private static final SecureRandom RANDOM = new SecureRandom();

    private TraceContext() {}

    public static JobScope startJob() {
        String correlationId = UUID.randomUUID().toString();
        String traceId = randomHex(16);
        String spanId = randomHex(8);
        MDC.put("correlationId", correlationId);
        MDC.put("traceId", traceId);
        MDC.put("spanId", spanId);
        return new JobScope(correlationId, "00-" + traceId + "-" + spanId + "-01");
    }

    private static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        StringBuilder sb = new StringBuilder(bytes * 2);
        for (byte value : b) {
            sb.append(String.format("%02x", value));
        }
        return sb.toString();
    }

    public record JobScope(String correlationId, String traceparent) implements AutoCloseable {
        @Override
        public void close() {
            MDC.remove("correlationId");
            MDC.remove("traceId");
            MDC.remove("spanId");
        }
    }
}
