package eu.simpl.onboarding.client;

import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.ProblemType;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Resilience of outgoing calls (D23, patterns 'Retries', 'Circuit Breakers', 'Graceful Degradation'): connect
 * timeout 2 s, read timeout 5 s, idempotent calls retried twice after 200 ms and 400 ms, one circuit breaker per
 * dependency (opens at 50 percent failures over 20 calls, half-open after 30 s). A timeout answers 504
 * dependencyTimeout; a dependency that is down or an open breaker answers 503 dependencyUnavailable.
 */
@Component
public class Dependencies {

    private static final Logger LOG = LoggerFactory.getLogger(Dependencies.class);

    public enum Dependency { KEYCLOAK, IDENTITY_PROVIDER, SECURITY_ATTRIBUTES_PROVIDER, USERS_ROLES, TIER1_AUTH }

    private final CircuitBreakerRegistry breakers;
    private final RetryConfig retryConfig;

    public Dependencies() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(20)
                .minimumNumberOfCalls(20)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .permittedNumberOfCallsInHalfOpenState(2)
                .recordException(Dependencies::isDependencyFailure)
                .build();
        this.breakers = CircuitBreakerRegistry.of(config);
        this.retryConfig = RetryConfig.custom()
                .maxAttempts(3)
                .intervalFunction(IntervalFunction.ofExponentialBackoff(Duration.ofMillis(200), 2.0))
                .retryOnException(Dependencies::isRetryable)
                .build();
    }

    /** Request factory with the D23 timeouts and no redirects. */
    public static JdkClientHttpRequestFactory requestFactory(Duration readTimeout) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(readTimeout);
        return factory;
    }

    public <T> T idempotent(Dependency dependency, Supplier<T> call) {
        Retry retry = Retry.of(dependency.name(), retryConfig);
        return run(dependency, Retry.decorateSupplier(retry, call));
    }

    public <T> T once(Dependency dependency, Supplier<T> call) {
        return run(dependency, call);
    }

    private <T> T run(Dependency dependency, Supplier<T> call) {
        CircuitBreaker breaker = breakers.circuitBreaker(dependency.name());
        try {
            return breaker.executeSupplier(call);
        } catch (CallNotPermittedException e) {
            throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, name(dependency) + " is not available");
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            if (isTimeout(e)) {
                LOG.warn("dependency {} timed out", dependency);
                throw new ApiException(ProblemType.DEPENDENCY_TIMEOUT, name(dependency) + " did not answer in time");
            }
            LOG.warn("dependency {} failed: {}", dependency, e.getClass().getSimpleName());
            throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, name(dependency) + " is not available");
        }
    }

    /** The dependency answered, but with something this component cannot use: 503. */
    public static ApiException unusable(Dependency dependency) {
        return new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, name(dependency) + " gave an unusable answer");
    }

    public CircuitBreaker.State state(Dependency dependency) {
        return breakers.circuitBreaker(dependency.name()).getState();
    }

    static String name(Dependency dependency) {
        return switch (dependency) {
            case KEYCLOAK -> "The identity provider (Keycloak)";
            case IDENTITY_PROVIDER -> "The Identity Provider";
            case SECURITY_ATTRIBUTES_PROVIDER -> "The Security Attributes Provider";
            case USERS_ROLES -> "Users and Roles";
            case TIER1_AUTH -> "The Tier 1 authentication provider";
        };
    }

    static boolean isTimeout(Throwable e) {
        Throwable t = e;
        while (t != null) {
            if (t instanceof HttpTimeoutException || t instanceof SocketTimeoutException) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }

    static boolean isDependencyFailure(Throwable e) {
        return e instanceof ResourceAccessException || e instanceof HttpServerErrorException
                || e instanceof ClientAuthorizationException || e instanceof DependencyAnswerException;
    }

    /** Connection failures and 5xx are retried; timeouts are not (the caller sees 504 at once). */
    static boolean isRetryable(Throwable e) {
        return (e instanceof ResourceAccessException && !isTimeout(e)) || e instanceof HttpServerErrorException;
    }

    /** The dependency answered with something this component cannot use. */
    public static class DependencyAnswerException extends RuntimeException {
        public DependencyAnswerException(String message) {
            super(message);
        }
    }
}
