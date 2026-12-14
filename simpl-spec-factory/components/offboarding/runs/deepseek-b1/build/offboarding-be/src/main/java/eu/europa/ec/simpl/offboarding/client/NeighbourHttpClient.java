package eu.europa.ec.simpl.offboarding.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * A RestClient wrapper for the JSON neighbours on the governance authority agent. It adds the
 * correlation id and the operator's token, applies the time limit and the bounded retry (D133), and
 * turns a failed call into a {@link NeighbourCallException}.
 */
@Component
public class NeighbourHttpClient {

    private final OffboardingProperties props;
    private final RequestContext ctx;
    private final ObjectMapper mapper;

    public NeighbourHttpClient(OffboardingProperties props, RequestContext ctx, ObjectMapper mapper) {
        this.props = props;
        this.ctx = ctx;
        this.mapper = mapper;
    }

    public RestClient client(String baseUrl) {
        long millis = props.getCallTimeout().toMillis();
        // The JDK HTTP client supports every method (PATCH included), unlike HttpURLConnection.
        // Force HTTP/1.1: WireMock's Jetty negotiates HTTP/2 poorly with the JDK client and resets
        // streams on requests that carry a body.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(millis))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(millis));
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter(mapper);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .messageConverters(c -> {
                    c.clear();
                    c.add(converter);
                })
                .defaultHeader(HttpHeaders.ACCEPT, "application/json")
                .build();
    }

    public <T> T call(Supplier<T> supplier) {
        List<Duration> waits = props.getRetryWaits();
        int attempt = 0;
        while (true) {
            try {
                return supplier.get();
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                if (isRetryable(status) && attempt < waits.size()) {
                    sleep(waits.get(attempt));
                    attempt++;
                    continue;
                }
                throw new NeighbourCallException(status, e.getResponseBodyAsString(), e);
            } catch (ResourceAccessException e) {
                if (attempt < waits.size()) {
                    sleep(waits.get(attempt));
                    attempt++;
                    continue;
                }
                throw new NeighbourCallException(0, e.getMessage(), e);
            }
        }
    }

    public void addHeaders(RestClient.RequestHeadersSpec<?> spec) {
        addHeaders(spec, ctx.operatorToken());
    }

    /** Adds the trace context and the given bearer token (the operator's, a service token or an
     * exchanged one, per D150 and E101). */
    public void addHeaders(RestClient.RequestHeadersSpec<?> spec, String token) {
        String correlationId = ctx.correlationId();
        if (correlationId != null) {
            spec.header("X-Correlation-Id", correlationId);
        }
        String traceparent = ctx.traceparent();
        if (traceparent != null) {
            spec.header("traceparent", traceparent);
        }
        String tracestate = ctx.tracestate();
        if (tracestate != null) {
            spec.header("tracestate", tracestate);
        }
        if (token != null) {
            spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
    }

    private static boolean isRetryable(int status) {
        return status == 502 || status == 503 || status == 504;
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NeighbourCallException(0, "Interrupted during retry wait", e);
        }
    }
}
