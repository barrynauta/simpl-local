package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.TimeUnit;

/** Latency, errors and circuit state of the calls to DOME (section 6). Every series exists from the start, at 0. */
class DomeMetrics {

    private static final String CALLS = "dome.calls";
    private static final String ERRORS = "dome.call.errors";
    private static final String OPERATION = "operation";
    private static final int CLIENT_ERROR = 400;
    private static final int SERVER_ERROR = 500;

    /** Kinds of errors. */
    private enum ErrorKind {
        TIMEOUT("timeout"),
        CONNECTION("connection"),
        STATUS_4XX("4xx"),
        STATUS_5XX("5xx");

        private final String label;

        ErrorKind(String label) {
            this.label = label;
        }
    }

    private final MeterRegistry registry;

    DomeMetrics(MeterRegistry registry) {
        this.registry = registry;
        for (DomeRequest.Operation operation : DomeRequest.Operation.values()) {
            timer(operation);
            for (ErrorKind kind : ErrorKind.values()) {
                errors(operation, kind);
            }
        }
    }

    /** Publishes the state of a circuit: 0 closed, 1 open, 2 half open. */
    void watch(DomeChannel channel, CircuitBreaker circuit) {
        Gauge.builder("dome.circuit.state", circuit, c -> c.getState().getOrder())
                .description("State of the circuit to DOME: 0 closed, 1 open, 2 half open")
                .tag("circuit", channel.label())
                .register(registry);
    }

    void answered(DomeRequest.Operation operation, int status, long nanos) {
        timer(operation).record(nanos, TimeUnit.NANOSECONDS);
        if (status >= SERVER_ERROR) {
            errors(operation, ErrorKind.STATUS_5XX).increment();
        } else if (status >= CLIENT_ERROR) {
            errors(operation, ErrorKind.STATUS_4XX).increment();
        }
    }

    void notAnswered(DomeRequest.Operation operation, boolean timeout, long nanos) {
        timer(operation).record(nanos, TimeUnit.NANOSECONDS);
        errors(operation, timeout ? ErrorKind.TIMEOUT : ErrorKind.CONNECTION).increment();
    }

    private Timer timer(DomeRequest.Operation operation) {
        return Timer.builder(CALLS)
                .description("Calls to DOME and their duration")
                .tag(OPERATION, operation.label())
                .register(registry);
    }

    private Counter errors(DomeRequest.Operation operation, ErrorKind kind) {
        return Counter.builder(ERRORS)
                .description("Calls to DOME that failed")
                .tag(OPERATION, operation.label())
                .tag("kind", kind.label)
                .register(registry);
    }
}
