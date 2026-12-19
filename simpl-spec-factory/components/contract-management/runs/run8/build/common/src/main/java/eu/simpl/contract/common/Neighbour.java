package eu.simpl.contract.common;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * One neighbour behind its two circuit breakers (D32, D59, D64, API-X05): one for calls inside a request and one
 * for background calls. Timeouts come from the RestClient's request factory.
 */
public class Neighbour {

    /** Which breaker a call goes through (D64). */
    public enum Mode {
        REQUEST,
        BACKGROUND
    }

    private final String name;
    private final String baseUrl;
    private final RestClient client;
    private final CircuitBreaker requestBreaker;
    private final CircuitBreaker backgroundBreaker;

    public Neighbour(String name, String baseUrl, RestClient client, CircuitBreakers breakers) {
        this.name = name;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.client = client;
        this.requestBreaker = breakers.breaker(name + "-request");
        this.backgroundBreaker = breakers.breaker(name + "-background");
    }

    public String name() {
        return name;
    }

    public CircuitBreaker breaker(Mode mode) {
        return mode == Mode.REQUEST ? requestBreaker : backgroundBreaker;
    }

    /**
     * Calls the neighbour.
     *
     * @param mode request or background breaker
     * @param method HTTP method
     * @param path path below the base URL
     * @param body JSON body bytes or null
     * @param headers extra headers
     * @return the answer when it is not a failure
     * @throws NeighbourFailure on a 5xx, timeout, connection failure or open breaker
     */
    public NeighbourResponse call(Mode mode, HttpMethod method, String path, byte[] body, Map<String, String> headers) {
        CircuitBreaker breaker = breaker(mode);
        try {
            return breaker.executeSupplier(() -> exchange(method, path, body, headers));
        } catch (CallNotPermittedException e) {
            throw new NeighbourFailure(name, NeighbourFailure.Kind.OPEN, 0, e);
        }
    }

    private NeighbourResponse exchange(HttpMethod method, String path, byte[] body, Map<String, String> headers) {
        try {
            RestClient.RequestBodySpec spec = client.method(method)
                    .uri(java.net.URI.create(baseUrl + path))
                    .accept(MediaType.APPLICATION_JSON)
                    .headers(h -> {
                        headers.forEach(h::set);
                        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
                        if (correlationId != null) {
                            h.set(CorrelationIdFilter.HEADER, correlationId);
                        }
                    });
            if (body != null) {
                spec = spec.contentType(MediaType.APPLICATION_JSON).body(body);
            }
            NeighbourResponse response = spec.exchange((request, answer) -> new NeighbourResponse(
                    answer.getStatusCode().value(),
                    new String(answer.getBody().readAllBytes(), StandardCharsets.UTF_8)));
            if (response.status() >= 500) {
                throw new NeighbourFailure(name, NeighbourFailure.Kind.SERVER_ERROR, response.status(), null);
            }
            return response;
        } catch (ResourceAccessException e) {
            throw new NeighbourFailure(name, kindOf(e), 0, e);
        }
    }

    static NeighbourFailure.Kind kindOf(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof HttpConnectTimeoutException
                    || t instanceof ConnectException
                    || t instanceof UnknownHostException) {
                return NeighbourFailure.Kind.CONNECTION;
            }
            if (t instanceof HttpTimeoutException || t instanceof java.net.SocketTimeoutException) {
                return NeighbourFailure.Kind.TIMEOUT;
            }
        }
        return NeighbourFailure.Kind.CONNECTION;
    }
}
