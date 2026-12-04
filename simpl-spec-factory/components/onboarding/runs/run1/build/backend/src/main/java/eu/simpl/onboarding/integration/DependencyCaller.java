package eu.simpl.onboarding.integration;

import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.ProblemType;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Calls a dependency with the behaviour of decision D23: connect timeout 2 s, read timeout 5 s, idempotent calls
 * retried twice (200 ms, 400 ms), one circuit breaker per dependency (opens at 50 percent failures over 20 calls,
 * half-open after 30 s). The caller sees 504 dependencyTimeout after a timeout and 503 dependencyUnavailable otherwise.
 * Patterns: Circuit Breaker, Retry with exponential backoff, Timeout (resilience4j).
 */
@Component
public class DependencyCaller {

    public static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    public static final Duration READ_TIMEOUT = Duration.ofSeconds(5);

    private final CircuitBreakerRegistry breakers;
    private final Map<String, Retry> retries = new ConcurrentHashMap<>();
    private final RetryConfig retryConfig;

    public DependencyCaller() {
        this.breakers = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(20)
                .minimumNumberOfCalls(20)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .recordException(DependencyCaller::isDependencyFailure)
                .build());
        this.retryConfig = RetryConfig.custom()
                .maxAttempts(3)
                .intervalFunction(IntervalFunction.ofExponentialBackoff(Duration.ofMillis(200), 2.0))
                .retryOnException(DependencyCaller::isDependencyFailure)
                .build();
    }

    /** A request factory with the D23 timeouts and no redirects. The client lives as long as the factory. */
    @SuppressWarnings("PMD.CloseResource")
    public static JdkClientHttpRequestFactory requestFactory(Duration readTimeout) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(readTimeout);
        return factory;
    }

    /**
     * Runs an idempotent call with retries and the breaker.
     *
     * @param dependency the dependency name (one breaker each)
     * @param call the call
     * @param <T> the result type
     * @return the result
     * @throws ApiException 503 or 504 when the dependency fails
     */
    public <T> T idempotent(String dependency, Supplier<T> call) {
        Retry retry = retries.computeIfAbsent(dependency, d -> Retry.of(d, retryConfig));
        Supplier<T> guarded = CircuitBreaker.decorateSupplier(breakers.circuitBreaker(dependency), call);
        return run(Retry.decorateSupplier(retry, guarded));
    }

    /**
     * Runs a call once (not idempotent) with the breaker.
     *
     * @param dependency the dependency name
     * @param call the call
     * @param <T> the result type
     * @return the result
     * @throws ApiException 503 or 504 when the dependency fails
     */
    public <T> T once(String dependency, Supplier<T> call) {
        return run(CircuitBreaker.decorateSupplier(breakers.circuitBreaker(dependency), call));
    }

    private static <T> T run(Supplier<T> call) {
        try {
            return call.get();
        } catch (CallNotPermittedException e) {
            throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is not available", e);
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            throw translate(e);
        }
    }

    /**
     * Turns a client failure into the problem the caller sees.
     *
     * @param e the failure
     * @return 504 for a timeout, 503 for anything else
     */
    public static ApiException translate(RuntimeException e) {
        if (isTimeout(e)) {
            return new ApiException(ProblemType.DEPENDENCY_TIMEOUT, "A dependency did not answer in time", e);
        }
        return new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is not available", e);
    }

    static boolean isTimeout(Throwable e) {
        Throwable current = e;
        while (current != null) {
            if (current instanceof HttpTimeoutException || current instanceof SocketTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    static boolean isDependencyFailure(Throwable e) {
        if (e instanceof RestClientResponseException response) {
            return response.getStatusCode().is5xxServerError();
        }
        return e instanceof ResourceAccessException
                || e instanceof RestClientException
                || e instanceof IOException
                || e instanceof InvalidAnswerException;
    }

    /** The dependency answered, but not in the agreed format (rule OWA-API10). */
    public static class InvalidAnswerException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public InvalidAnswerException(String message) {
            super(message);
        }
    }
}
