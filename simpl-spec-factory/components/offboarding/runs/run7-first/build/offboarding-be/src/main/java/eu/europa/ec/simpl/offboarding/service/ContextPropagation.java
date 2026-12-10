package eu.europa.ec.simpl.offboarding.service;

import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.MDC;

/** Carries the log context (correlation id, trace id) into worker threads. */
public final class ContextPropagation {
    private ContextPropagation() {}

    public static <T> Supplier<T> wrap(Supplier<T> task) {
        Map<String, String> mdc = MDC.getCopyOfContextMap();
        return () -> {
            Map<String, String> previous = MDC.getCopyOfContextMap();
            try {
                if (mdc != null) {
                    MDC.setContextMap(mdc);
                }
                return task.get();
            } finally {
                if (previous != null) {
                    MDC.setContextMap(previous);
                } else {
                    MDC.clear();
                }
            }
        };
    }
}
