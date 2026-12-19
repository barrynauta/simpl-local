package eu.simpl.contract.common.outbound;

import eu.simpl.contract.common.web.Correlation;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Outgoing HTTP calls (D32): connect timeout 2 s, read timeout 5 s, one circuit breaker per neighbour that counts
 * 5xx, timeouts and connection failures (D59), never 4xx. No retry inside a request. Every call carries the
 * correlation id and a traceparent (E7, Q7). Built on Spring RestClient and Resilience4j (REUSE-02).
 */
public class Outbound {
    private static final int MAX_BODY = 4 * 1024 * 1024;
    private final RestClient client;
    private final CircuitBreakerRegistry breakers;

    public Outbound(Duration connectTimeout, Duration readTimeout, Duration openTime) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);
        this.client = RestClient.builder().requestFactory(factory).build();
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .minimumNumberOfCalls(10)
                .failureRateThreshold(50)
                .waitDurationInOpenState(openTime)
                .permittedNumberOfCallsInHalfOpenState(1)
                .recordExceptions(Failure.class)
                .build();
        this.breakers = CircuitBreakerRegistry.of(config);
    }

    public CircuitBreaker breaker(String neighbour) {
        return breakers.circuitBreaker(neighbour);
    }

    /** Calls a neighbour; answers 2xx to 4xx, throws DependencyException for everything else. */
    public HttpAnswer call(
            String neighbour, HttpMethod method, String url, String jsonBody, Map<String, String> headers) {
        CircuitBreaker breaker = breaker(neighbour);
        try {
            return breaker.executeCallable(() -> exchange(neighbour, method, url, jsonBody, headers));
        } catch (CallNotPermittedException e) {
            throw new DependencyException(neighbour, DependencyException.Kind.CIRCUIT_OPEN, 0);
        } catch (Failure f) {
            throw f.cause;
        } catch (DependencyException e) {
            throw e;
        } catch (Exception e) {
            throw new DependencyException(neighbour, DependencyException.Kind.CONNECTION, 0);
        }
    }

    private HttpAnswer exchange(
            String neighbour, HttpMethod method, String url, String jsonBody, Map<String, String> headers)
            throws Failure {
        try {
            RestClient.RequestBodySpec spec = client.method(method)
                    .uri(java.net.URI.create(url))
                    .header(Correlation.HEADER, Correlation.current())
                    .header(Correlation.TRACEPARENT, Correlation.outgoingTraceparent())
                    .accept(MediaType.APPLICATION_JSON, MediaType.ALL);
            headers.forEach(spec::header);
            if (jsonBody != null) {
                spec.contentType(MediaType.APPLICATION_JSON).body(jsonBody);
            }
            HttpAnswer answer =
                    spec.exchange((rq, rs) -> new HttpAnswer(rs.getStatusCode().value(), read(rs.getBody())), true);
            if (answer.status() >= 500) {
                throw new Failure(
                        new DependencyException(neighbour, DependencyException.Kind.SERVER_ERROR, answer.status()));
            }
            return answer;
        } catch (ResourceAccessException e) {
            throw new Failure(new DependencyException(neighbour, kindOf(e), 0));
        }
    }

    static DependencyException.Kind kindOf(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof HttpConnectTimeoutException || t instanceof ConnectException) {
                return DependencyException.Kind.CONNECTION;
            }
            if (t instanceof HttpTimeoutException || t instanceof SocketTimeoutException) {
                return DependencyException.Kind.TIMEOUT;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return DependencyException.Kind.CONNECTION;
    }

    private static String read(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        byte[] bytes = in.readNBytes(MAX_BODY);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** Marks a call as failed for the circuit breaker. */
    static final class Failure extends Exception {
        final DependencyException cause;

        Failure(DependencyException cause) {
            super(cause.getMessage(), null, false, false);
            this.cause = cause;
        }
    }
}
