package eu.simpl.contract.common.client;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Builds neighbour clients with the timeouts of D32 and two Resilience4j breakers each (D64): open at
 * 50 % failures over the last 10 calls, open for the configured time, half-open lets one call through.
 */
public class NeighbourClientFactory {

    private final RestClient.Builder builder;
    private final CircuitBreakerRegistry registry;
    private final Duration connectTimeout;

    public NeighbourClientFactory(RestClient.Builder builder, Duration openTime, Duration connectTimeout) {
        this.builder = builder;
        this.connectTimeout = connectTimeout;
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .minimumNumberOfCalls(10)
                .failureRateThreshold(50)
                .waitDurationInOpenState(openTime)
                .permittedNumberOfCallsInHalfOpenState(1)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .recordExceptions(NeighbourException.class)
                .build();
        this.registry = CircuitBreakerRegistry.of(config);
    }

    public NeighbourClient create(String name, String baseUrl, Duration readTimeout, Map<String, String> headers) {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);
        RestClient rest =
                builder.clone().baseUrl(baseUrl).requestFactory(factory).build();
        CircuitBreaker request = registry.circuitBreaker(name + "-request");
        CircuitBreaker background = registry.circuitBreaker(name + "-background");
        return new NeighbourClient(name, rest, request, background, headers);
    }

    public CircuitBreakerRegistry registry() {
        return registry;
    }
}
