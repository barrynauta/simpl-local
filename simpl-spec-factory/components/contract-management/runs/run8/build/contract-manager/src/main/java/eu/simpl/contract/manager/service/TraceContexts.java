package eu.simpl.contract.manager.service;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Keeps the trace of a request across the outbox (Q7, E7): a background task continues the trace of the request that
 * created it, so its outgoing calls carry the same trace id in traceparent.
 */
@Component
public class TraceContexts {

    static final String TRACEPARENT = "traceparent";

    private final ObjectProvider<Tracer> tracer;
    private final ObjectProvider<Propagator> propagator;

    public TraceContexts(ObjectProvider<Tracer> tracer, ObjectProvider<Propagator> propagator) {
        this.tracer = tracer;
        this.propagator = propagator;
    }

    /**
     * Returns the W3C traceparent of the current span.
     *
     * @return the traceparent, null without a current span
     */
    public String current() {
        Tracer t = tracer.getIfAvailable();
        Span span = t == null ? null : t.currentSpan();
        if (span == null) {
            return null;
        }
        TraceContext context = span.context();
        String flags = Boolean.FALSE.equals(context.sampled()) ? "00" : "01";
        return "00-" + context.traceId() + "-" + context.spanId() + "-" + flags;
    }

    /**
     * Starts a span that continues the given trace and puts it in scope.
     *
     * @param traceParent stored traceparent, may be null
     * @return a handle that ends the span and leaves the scope
     */
    public Scope continueTrace(String traceParent) {
        Tracer t = tracer.getIfAvailable();
        Propagator p = propagator.getIfAvailable();
        if (traceParent == null || t == null || p == null) {
            return () -> {};
        }
        Span span = p.extract(Map.of(TRACEPARENT, traceParent), Map::get)
                .name("background-task")
                .start();
        Tracer.SpanInScope inScope = t.withSpan(span);
        return () -> {
            inScope.close();
            span.end();
        };
    }

    /** The scope of a continued trace. */
    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
