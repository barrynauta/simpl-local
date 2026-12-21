package eu.simpl.contract.common.client;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Outgoing HTTP calls to one neighbour through Spring's RestClient, each through the circuit breaker
 * of its kind (D32, D59, D64). A 5xx, a timeout or a connection failure is a failure; a 4xx is an
 * answer. No retry happens here.
 */
public class NeighbourClient {

    static final int MAX_BODY = 4 * 1024 * 1024;

    private final String name;
    private final RestClient rest;
    private final CircuitBreaker requestBreaker;
    private final CircuitBreaker backgroundBreaker;
    private final Map<String, String> fixedHeaders;

    public NeighbourClient(
            String name,
            RestClient rest,
            CircuitBreaker requestBreaker,
            CircuitBreaker backgroundBreaker,
            Map<String, String> fixedHeaders) {
        this.name = name;
        this.rest = rest;
        this.requestBreaker = requestBreaker;
        this.backgroundBreaker = backgroundBreaker;
        this.fixedHeaders = Map.copyOf(fixedHeaders);
    }

    public String name() {
        return name;
    }

    public CircuitBreaker breaker(CallKind kind) {
        return kind == CallKind.REQUEST ? requestBreaker : backgroundBreaker;
    }

    /**
     * @param uriTemplate path relative to the neighbour's base URL, with {placeholders}
     * @param body JSON text or null for no body
     * @throws NeighbourException on breaker open, timeout, connection failure or 5xx
     */
    public NeighbourResponse call(CallKind kind, HttpMethod method, String uriTemplate, String body, Object... vars) {
        try {
            return breaker(kind).executeCallable(() -> send(method, uriTemplate, body, vars));
        } catch (CallNotPermittedException e) {
            throw new NeighbourException(name, NeighbourException.Reason.BREAKER_OPEN, 0, e);
        } catch (NeighbourException e) {
            throw e;
        } catch (Exception e) {
            throw new NeighbourException(name, NeighbourException.Reason.CONNECTION, 0, e);
        }
    }

    private NeighbourResponse send(HttpMethod method, String uriTemplate, String body, Object... vars) {
        RestClient.RequestBodySpec spec = rest.method(method).uri(uriTemplate, vars);
        fixedHeaders.forEach(spec::header);
        String correlationId = MDC.get("correlationId");
        if (correlationId != null) {
            spec.header("X-Correlation-Id", correlationId);
        }
        spec.accept(MediaType.APPLICATION_JSON);
        if (body != null) {
            spec.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        NeighbourResponse response;
        try {
            response = spec.exchange((request, answer) -> {
                int status = answer.getStatusCode().value();
                return new NeighbourResponse(status, read(answer.getBody()));
            });
        } catch (ResourceAccessException e) {
            throw new NeighbourException(name, classify(e), 0, e);
        } catch (RuntimeException e) {
            throw new NeighbourException(name, NeighbourException.Reason.CONNECTION, 0, e);
        }
        if (response.status() >= 500) {
            throw new NeighbourException(name, NeighbourException.Reason.SERVER_ERROR, response.status(), null);
        }
        return response;
    }

    private static String read(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        try (InputStream in = stream) {
            return new String(in.readNBytes(MAX_BODY), StandardCharsets.UTF_8);
        }
    }

    static NeighbourException.Reason classify(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SocketTimeoutException || t instanceof HttpTimeoutException) {
                return NeighbourException.Reason.TIMEOUT;
            }
        }
        return NeighbourException.Reason.CONNECTION;
    }
}
