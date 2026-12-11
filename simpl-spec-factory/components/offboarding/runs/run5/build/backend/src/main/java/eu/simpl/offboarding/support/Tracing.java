package eu.simpl.offboarding.support;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** W3C trace context through OpenTelemetry (D139): accept traceparent, start one when absent, pass it on. */
public final class Tracing {
  private static final SdkTracerProvider PROVIDER = SdkTracerProvider.builder().build();
  private static final Tracer TRACER = PROVIDER.get("offboarding-be");
  private static final W3CTraceContextPropagator PROPAGATOR = W3CTraceContextPropagator.getInstance();

  private Tracing() {}

  /** Starts a span as child of the incoming traceparent (if any). */
  public static Span start(String name, Function<String, String> headers, SpanKind kind) {
    Context parent = PROPAGATOR.extract(Context.root(), headers, new TextMapGetter<Function<String, String>>() {
      @Override
      public Iterable<String> keys(Function<String, String> carrier) {
        return List.of("traceparent", "tracestate");
      }

      @Override
      public String get(Function<String, String> carrier, String key) {
        return carrier == null ? null : carrier.apply(key);
      }
    });
    return TRACER.spanBuilder(name).setParent(parent).setSpanKind(kind).startSpan();
  }

  public static String traceparent(Span span) {
    Map<String, String> carrier = new HashMap<>();
    PROPAGATOR.inject(Context.root().with(span), carrier, Map::put);
    return carrier.get("traceparent");
  }
}
