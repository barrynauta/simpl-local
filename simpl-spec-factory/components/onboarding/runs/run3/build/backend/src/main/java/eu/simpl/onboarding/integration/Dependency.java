package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.ProblemType;
import eu.simpl.onboarding.web.TraceContext;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Map;
import java.util.function.Supplier;
import javax.net.ssl.SSLContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One outgoing dependency of D23: connect timeout 2 s, read timeout 5 s, idempotent calls retried twice (200 ms, 400
 * ms), and a circuit breaker that opens at 50 percent failures over 20 calls and half-opens after 30 s. A timeout
 * answers 504 dependencyTimeout; an unreachable or failing dependency, or an open breaker, answers 503.
 */
public class Dependency {

    private static final Logger LOG = LoggerFactory.getLogger(Dependency.class);
    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    static final Duration READ_TIMEOUT = Duration.ofSeconds(5);

    private final String name;
    private final HttpClient client;
    private final CircuitBreaker breaker;
    private final Retry retry;

    public Dependency(String name, SSLContext ssl) {
        this.name = name;
        this.client = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .sslContext(ssl)
                .build();
        this.breaker = CircuitBreaker.of(
                name,
                CircuitBreakerConfig.custom()
                        .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                        .slidingWindowSize(20)
                        .minimumNumberOfCalls(20)
                        .failureRateThreshold(50)
                        .waitDurationInOpenState(Duration.ofSeconds(30))
                        .recordException(e -> e instanceof DependencyFailure)
                        .build());
        this.retry = Retry.of(
                name,
                RetryConfig.custom()
                        .maxAttempts(3)
                        .intervalFunction(IntervalFunction.ofExponentialBackoff(Duration.ofMillis(200), 2.0))
                        .retryOnException(e -> e instanceof DependencyFailure f && !f.timeout)
                        .build());
    }

    /** An HTTP answer: status and raw body. */
    public record Answer(int status, byte[] body) {
        public boolean ok() {
            return status >= 200 && status < 300;
        }
    }

    /** A failed call: unreachable, a 5xx answer or a timeout. */
    static final class DependencyFailure extends RuntimeException {
        final boolean timeout;

        DependencyFailure(String message, boolean timeout, Throwable cause) {
            super(message, cause);
            this.timeout = timeout;
        }
    }

    public static HttpRequest.Builder request(String url, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url)).timeout(READ_TIMEOUT);
        builder.header("traceparent", TraceContext.outgoingTraceparent());
        headers.forEach(builder::header);
        return builder;
    }

    /**
     * Sends a request; 5xx answers, I/O errors and timeouts count as failures, 4xx answers are returned to the
     * caller. Idempotent calls are retried.
     */
    public Answer call(HttpRequest request, boolean idempotent) {
        Supplier<Answer> attempt = CircuitBreaker.decorateSupplier(breaker, () -> send(request));
        if (idempotent) {
            attempt = Retry.decorateSupplier(retry, attempt);
        }
        try {
            return attempt.get();
        } catch (CallNotPermittedException e) {
            LOG.warn("Circuit breaker of {} is open", name);
            throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The " + name + " is unavailable", e);
        } catch (DependencyFailure e) {
            LOG.warn("Call to {} failed: {}", name, e.getMessage());
            if (e.timeout) {
                throw new ApiException(ProblemType.DEPENDENCY_TIMEOUT, "The " + name + " did not answer in time", e);
            }
            throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The " + name + " is unavailable", e);
        }
    }

    private Answer send(HttpRequest request) {
        try {
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 500) {
                throw new DependencyFailure("status " + response.statusCode(), false, null);
            }
            return new Answer(response.statusCode(), response.body());
        } catch (HttpTimeoutException e) {
            throw new DependencyFailure("timeout", true, e);
        } catch (IOException e) {
            throw new DependencyFailure(e.getClass().getSimpleName(), false, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DependencyFailure("interrupted", false, e);
        }
    }

    /** Raises 503 for an answer the component cannot use. */
    public ApiException unusable(Answer answer) {
        LOG.warn("Unexpected answer from {}: status {}", name, answer.status());
        return new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The " + name + " gave an invalid answer");
    }

    public String name() {
        return name;
    }
}
