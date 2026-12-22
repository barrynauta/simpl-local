package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import java.util.Set;
import org.apache.camel.Exchange;
import org.apache.camel.InvalidPayloadException;
import org.apache.camel.builder.RouteBuilder;

/**
 * The Camel routes to DOME, one pair per channel. The inner route is one attempt inside the circuit breaker; the outer
 * route repeats it for a search, once (AD-05). Work items repeat an attempt through their own schedule (AD-07).
 */
class DomeRoutes extends RouteBuilder {

    private static final Set<Integer> RETRYABLE_CLIENT_ERRORS = Set.of(408, 429);

    private final DomeCalls calls;
    private final int searchRetries;

    DomeRoutes(DomeCalls calls, int searchRetries) {
        this.calls = calls;
        this.searchRetries = searchRetries;
    }

    @Override
    public void configure() {
        for (DomeChannel channel : DomeChannel.values()) {
            int retries = channel == DomeChannel.SEARCH ? searchRetries : 0;
            from(channel.endpoint())
                    .routeId("dome-" + channel.label())
                    .onException(DomeException.Technical.class)
                    .maximumRedeliveries(retries)
                    .redeliveryDelay(0)
                    .logExhausted(false)
                    .end()
                    .to(channel.attemptEndpoint());
            from(channel.attemptEndpoint())
                    .routeId("dome-" + channel.label() + "-attempt")
                    .errorHandler(noErrorHandler())
                    .circuitBreaker()
                    .resilience4jConfiguration()
                    .circuitBreaker(channel.circuitName())
                    .throwExceptionWhenHalfOpenOrOpenState(true)
                    .end()
                    .process(exchange -> send(channel, exchange))
                    .end()
                    .process(DomeRoutes::refuseRetryable);
        }
    }

    private void send(DomeChannel channel, Exchange exchange) throws InvalidPayloadException {
        DomeRequest request = exchange.getMessage().getMandatoryBody(DomeRequest.class);
        exchange.setProperty(DomeGateway.ANSWER, calls.send(channel, request));
    }

    /** 408 and 429 are technical errors for a retry, but no failure for the circuit (V21, V23). */
    private static void refuseRetryable(Exchange exchange) {
        DomeAnswer answer = exchange.getProperty(DomeGateway.ANSWER, DomeAnswer.class);
        if (answer != null && RETRYABLE_CLIENT_ERRORS.contains(answer.status())) {
            throw new DomeException.Technical(answer.status(), DomeErrors.reason(answer.body()));
        }
    }
}
