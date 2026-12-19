package eu.simpl.contract.common;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.net.URI;
import java.util.Map;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * One neighbour service reached over HTTP with the timeouts and the circuit breaker of D32. No retry inside a
 * request; the correlation id and the trace context go with every call (E7, Q7).
 */
public class Neighbour {

    private final String name;
    private final String baseUrl;
    private final String apiKey;
    private final RestClient client;
    private final CircuitBreaker breaker;

    public Neighbour(String name, String baseUrl, String apiKey, RestClient client, CircuitBreaker breaker) {
        this.name = name;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.client = client;
        this.breaker = breaker;
    }

    public String name() {
        return name;
    }

    /** Builds a URI from a path template with encoded variables, relative to the base URL. */
    public URI uri(String pathTemplate, Map<String, ?> query, Object... vars) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + pathTemplate);
        if (query != null) {
            query.forEach(builder::queryParam);
        }
        return builder.encode().buildAndExpand(vars).toUri();
    }

    public NeighbourResponse post(URI uri, byte[] jsonBody) {
        return call(HttpMethod.POST, uri, jsonBody);
    }

    public NeighbourResponse get(URI uri) {
        return call(HttpMethod.GET, uri, null);
    }

    public NeighbourResponse patch(URI uri) {
        return call(HttpMethod.PATCH, uri, null);
    }

    /** Calls and fails with NeighbourException unless the answer is 2xx. */
    public NeighbourResponse expectSuccess(NeighbourResponse response) {
        if (!response.isSuccess()) {
            throw new NeighbourException(name, response.status(), ApiException.SERVER_ERROR_DETAIL, null);
        }
        return response;
    }

    NeighbourResponse call(HttpMethod method, URI uri, byte[] body) {
        try {
            return breaker.executeSupplier(() -> send(method, uri, body));
        } catch (CallNotPermittedException e) {
            throw new NeighbourException(name, 0, ApiException.SERVER_ERROR_DETAIL, e);
        } catch (NeighbourException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new NeighbourException(name, 0, ApiException.SERVER_ERROR_DETAIL, e);
        }
    }

    private NeighbourResponse send(HttpMethod method, URI uri, byte[] body) {
        RestClient.RequestBodySpec spec = client.method(method)
                .uri(uri)
                .accept(MediaType.APPLICATION_JSON)
                .header(Correlation.HEADER, Correlation.current());
        if (apiKey != null && !apiKey.isEmpty()) {
            spec = spec.header(ApiKeyFilter.HEADER, apiKey);
        }
        if (body != null) {
            spec = spec.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return spec.exchange((req, res) ->
                new NeighbourResponse(res.getStatusCode().value(), res.getBody().readAllBytes()));
    }
}
