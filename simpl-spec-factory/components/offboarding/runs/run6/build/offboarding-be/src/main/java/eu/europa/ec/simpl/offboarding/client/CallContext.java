package eu.europa.ec.simpl.offboarding.client;

import java.time.Instant;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * What every outbound call of one attempt carries: correlation id and traceparent (D127, D139), the operator's token
 * for the exchange (never forwarded, m4), and the deadline of the call (M6).
 */
public record CallContext(String correlationId, String traceparent, Jwt operator, Instant deadline) {
    public CallContext withDeadline(Instant d) {
        return new CallContext(correlationId, traceparent, operator, d);
    }
}
