package eu.simpl.contract.common;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.micrometer.observation.ObservationRegistry;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Creates neighbours that share the timeouts and circuit breaker of D32 and E5, and pass on traceparent (Q7). */
public class NeighbourFactory {

    private final RestClient.Builder builder;
    private final CircuitBreakerRegistry breakers;

    public NeighbourFactory(
            RestClient.Builder builder,
            ObservationRegistry observations,
            Duration connectTimeout,
            Duration readTimeout,
            Duration openDuration,
            ClientHttpRequestInterceptor... interceptors) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);
        RestClient.Builder configured = builder.clone().requestFactory(factory).observationRegistry(observations);
        for (ClientHttpRequestInterceptor interceptor : interceptors) {
            configured = configured.requestInterceptor(interceptor);
        }
        this.builder = configured;
        this.breakers = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .minimumNumberOfCalls(10)
                .failureRateThreshold(50)
                .waitDurationInOpenState(openDuration)
                .recordResult(NeighbourFactory::slowOrDown)
                .build());
    }

    /**
     * D32 protects against a neighbour that is slow or down. Timeouts and connection failures (exceptions) count, and
     * so do the gateway answers 502, 503 and 504. A neighbour that answers with its own error (500, 507) is up: the
     * caller still gets 500 for that call, but the answer does not open the breaker for everybody else.
     */
    static boolean slowOrDown(Object result) {
        if (!(result instanceof NeighbourResponse response)) {
            return false;
        }
        int status = response.status();
        return status == 502 || status == 503 || status == 504;
    }

    public Neighbour create(String name, String baseUrl, String apiKey) {
        return new Neighbour(name, baseUrl, apiKey, builder.build(), breakers.circuitBreaker(name));
    }
}
