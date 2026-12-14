package eu.europa.ec.simpl.offboarding.client;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * One HTTP call to a neighbour of the governance authority agent with the framework client (RestClient on the
 * JDK HttpClient), a per-call timeout, the correlation and trace headers, and a bounded answer size.
 */
public class NeighbourHttp {

    private final HttpClient httpClient;
    private final int maxAnswerBytes;

    public NeighbourHttp(HttpClient httpClient, int maxAnswerBytes) {
        this.httpClient = httpClient;
        this.maxAnswerBytes = maxAnswerBytes;
    }

    /**
     * Sends one request.
     *
     * @param method HTTP method
     * @param uri target
     * @param bearer token, or null
     * @param extraHeaders more headers
     * @param jsonBody body, or null
     * @param timeout time limit of this try
     * @return the answer
     * @throws RetryPolicy.TransientCallException for a timeout or a connection error
     */
    public HttpAnswer send(
            HttpMethod method,
            URI uri,
            String bearer,
            Map<String, String> extraHeaders,
            String jsonBody,
            Duration timeout) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(timeout);
        RestClient client = RestClient.builder().requestFactory(factory).build();
        try {
            RestClient.RequestBodySpec spec = client.method(method)
                    .uri(uri)
                    .accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON)
                    .headers(h -> {
                        if (bearer != null) {
                            h.setBearerAuth(bearer);
                        }
                        String correlationId = CallContext.correlationId();
                        if (correlationId != null) {
                            h.set(CallContext.CORRELATION_HEADER, correlationId);
                        }
                        h.set(CallContext.TRACEPARENT_HEADER, CallContext.outgoingTraceparent());
                        extraHeaders.forEach(h::set);
                    });
            if (jsonBody != null) {
                spec.contentType(MediaType.APPLICATION_JSON).body(jsonBody);
            }
            return spec.exchange((request, response) ->
                    new HttpAnswer(response.getStatusCode().value(), read(response.getBody())));
        } catch (ResourceAccessException e) {
            throw new RetryPolicy.TransientCallException("No answer from " + uri.getHost(), e);
        }
    }

    private String read(InputStream body) throws IOException {
        if (body == null) {
            return "";
        }
        byte[] bytes = body.readNBytes(maxAnswerBytes + 1);
        if (bytes.length > maxAnswerBytes) {
            throw new IOException("Answer larger than " + maxAnswerBytes + " bytes");
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
