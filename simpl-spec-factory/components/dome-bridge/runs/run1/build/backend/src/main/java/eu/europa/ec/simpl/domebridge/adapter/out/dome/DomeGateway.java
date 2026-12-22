package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.apache.camel.Exchange;
import org.apache.camel.ProducerTemplate;
import org.springframework.stereotype.Component;

/** Sends a request into the route of its channel and turns the outcome into an answer or a {@link DomeException}. */
@Component
class DomeGateway {

    static final String ANSWER = "domeAnswer";

    private final ProducerTemplate camel;
    private final DomeCircuits circuits;

    DomeGateway(ProducerTemplate camel, DomeCircuits circuits) {
        this.camel = camel;
        this.circuits = circuits;
    }

    /**
     * Sends the request and returns the answer with a 2xx status.
     *
     * @throws DomeException for every other outcome
     */
    DomeAnswer send(DomeChannel channel, DomeRequest request) {
        Exchange result = camel.request(
                channel.endpoint(), exchange -> exchange.getMessage().setBody(request));
        Exception failure = result.getException();
        if (failure instanceof DomeException known) {
            throw known;
        }
        if (failure instanceof CallNotPermittedException) {
            throw new DomeException.CircuitOpen(circuits.retryAfterSeconds(channel));
        }
        if (failure != null) {
            throw new IllegalStateException("The call to DOME failed: " + request, failure);
        }
        DomeAnswer answer = result.getProperty(ANSWER, DomeAnswer.class);
        if (!answer.isSuccessful()) {
            throw new DomeException.Rejection(answer.status(), DomeErrors.reason(answer.body()));
        }
        return answer;
    }
}
