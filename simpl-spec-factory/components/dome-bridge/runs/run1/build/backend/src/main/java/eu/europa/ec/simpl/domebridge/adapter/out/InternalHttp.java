package eu.europa.ec.simpl.domebridge.adapter.out;

import java.net.URI;
import java.util.Map;
import org.apache.camel.Exchange;
import org.apache.camel.ProducerTemplate;
import org.springframework.stereotype.Component;

/** Calls the services of the agent (OpenBao, Schema Manager, Identity Provider) through a Camel route. */
@Component
public class InternalHttp {

    /** Status and body of an answer. */
    public record Answer(int status, String body) {}

    /** The service gave no answer. */
    public static class NoAnswerException extends RuntimeException {
        NoAnswerException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private final ProducerTemplate camel;

    InternalHttp(ProducerTemplate camel) {
        this.camel = camel;
    }

    /**
     * Sends a request and returns the answer, whatever its status.
     *
     * @throws NoAnswerException when no answer came within the time limit
     */
    public Answer send(String method, URI uri, Map<String, String> headers, String body) {
        Exchange answer = camel.request(InternalHttpRoute.ENDPOINT, exchange -> {
            exchange.getMessage().setBody(body);
            headers.forEach(exchange.getMessage()::setHeader);
            exchange.getMessage().setHeader(Exchange.HTTP_METHOD, method);
            exchange.getMessage().setHeader(Exchange.HTTP_URI, uri.toString());
        });
        if (answer.getException() != null) {
            throw new NoAnswerException(uri.getHost() + " gave no answer", answer.getException());
        }
        return new Answer(
                answer.getMessage().getHeader(Exchange.HTTP_RESPONSE_CODE, Integer.class),
                answer.getMessage().getBody(String.class));
    }
}
