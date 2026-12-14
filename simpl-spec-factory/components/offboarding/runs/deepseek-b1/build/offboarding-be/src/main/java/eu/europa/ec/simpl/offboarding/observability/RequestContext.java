package eu.europa.ec.simpl.offboarding.observability;

import org.springframework.stereotype.Component;

/**
 * Per-request context: the correlation id (D127), the W3C trace context (D139), the operator's
 * bearer token and its subject. Held in a ThreadLocal, populated by the correlation filter and
 * cleared when the request ends.
 */
@Component
public class RequestContext {

    private final ThreadLocal<String> correlationId = new ThreadLocal<>();
    private final ThreadLocal<String> traceId = new ThreadLocal<>();
    private final ThreadLocal<String> spanId = new ThreadLocal<>();
    private final ThreadLocal<String> traceparent = new ThreadLocal<>();
    private final ThreadLocal<String> tracestate = new ThreadLocal<>();
    private final ThreadLocal<String> operatorToken = new ThreadLocal<>();
    private final ThreadLocal<String> operatorId = new ThreadLocal<>();

    public String correlationId() {
        return correlationId.get();
    }

    public void correlationId(String value) {
        correlationId.set(value);
    }

    public String traceId() {
        return traceId.get();
    }

    public void traceId(String value) {
        traceId.set(value);
    }

    public String spanId() {
        return spanId.get();
    }

    public void spanId(String value) {
        spanId.set(value);
    }

    public String traceparent() {
        return traceparent.get();
    }

    public void traceparent(String value) {
        traceparent.set(value);
    }

    public String tracestate() {
        return tracestate.get();
    }

    public void tracestate(String value) {
        tracestate.set(value);
    }

    public String operatorToken() {
        return operatorToken.get();
    }

    public void operatorToken(String value) {
        operatorToken.set(value);
    }

    public String operatorId() {
        return operatorId.get();
    }

    public void operatorId(String value) {
        operatorId.set(value);
    }

    public void clear() {
        correlationId.remove();
        traceId.remove();
        spanId.remove();
        traceparent.remove();
        tracestate.remove();
        operatorToken.remove();
        operatorId.remove();
    }

    /**
     * A snapshot of the per-request context, taken on one thread and restored on another, so the
     * executor threads that run the checks carry the correlation id, trace context and operator
     * token of the request that started the attempt (D127, D139).
     */
    public record Snapshot(
            String correlationId,
            String traceId,
            String spanId,
            String traceparent,
            String tracestate,
            String operatorToken,
            String operatorId) {}

    public Snapshot capture() {
        return new Snapshot(
                correlationId.get(),
                traceId.get(),
                spanId.get(),
                traceparent.get(),
                tracestate.get(),
                operatorToken.get(),
                operatorId.get());
    }

    public void restore(Snapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        correlationId.set(snapshot.correlationId());
        traceId.set(snapshot.traceId());
        spanId.set(snapshot.spanId());
        traceparent.set(snapshot.traceparent());
        tracestate.set(snapshot.tracestate());
        operatorToken.set(snapshot.operatorToken());
        operatorId.set(snapshot.operatorId());
    }
}
