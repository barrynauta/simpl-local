package eu.simpl.contract.common;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.io.IOException;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/** Passes the trace context (W3C traceparent) on every outgoing call (Q7), with a new span when none is current. */
public class TraceContextInterceptor implements ClientHttpRequestInterceptor {

    private final Tracer tracer;
    private final Propagator propagator;

    public TraceContextInterceptor(Tracer tracer, Propagator propagator) {
        this.tracer = tracer;
        this.propagator = propagator;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        Span span = tracer.nextSpan().name("http " + request.getMethod()).start();
        try (Tracer.SpanInScope scope = tracer.withSpan(span)) {
            propagator.inject(span.context(), request.getHeaders(), (headers, key, value) -> headers.set(key, value));
            return execution.execute(request, body);
        } finally {
            span.end();
        }
    }
}
