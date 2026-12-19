package eu.simpl.contract.common;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

/** Carries the correlation id and the trace context of the request into asynchronous work (Q7). */
public class MdcTaskDecorator implements TaskDecorator {

    private final Tracer tracer;

    public MdcTaskDecorator() {
        this(null);
    }

    /** With a tracer, the task runs in the caller's span, so its outgoing calls keep the incoming trace id. */
    public MdcTaskDecorator(Tracer tracer) {
        this.tracer = tracer;
    }

    @Override
    public Runnable decorate(Runnable runnable) {
        Map<String, String> context = MDC.getCopyOfContextMap();
        Span span = tracer == null ? null : tracer.currentSpan();
        return () -> {
            Map<String, String> previous = MDC.getCopyOfContextMap();
            if (context != null) {
                MDC.setContextMap(context);
            }
            try {
                runInSpan(runnable, span);
            } finally {
                restore(previous);
            }
        };
    }

    private void runInSpan(Runnable runnable, Span span) {
        if (span == null) {
            runnable.run();
            return;
        }
        try (Tracer.SpanInScope scope = tracer.withSpan(span)) {
            runnable.run();
        }
    }

    /** Restores the context of the running thread, which is the caller's own when the task runs on it. */
    static void restore(Map<String, String> previous) {
        if (previous == null) {
            MDC.clear();
        } else {
            MDC.setContextMap(previous);
        }
    }
}
