package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.service.NeighbourException;
import eu.europa.ec.simpl.offboarding.service.NeighbourException.Kind;
import java.util.function.Supplier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Shared request handling for the governance authority neighbours: headers, status mapping, bounded body. */
public final class HttpJson {
    static final JsonMapper JSON = JsonMapper.builder().build();

    private HttpJson() {}

    /** Executes a request and returns the body as JSON (null for no content); maps failures to NeighbourException. */
    static JsonNode exchange(String what, int maxBytes, Supplier<RestClient.RequestHeadersSpec<?>> request) {
        try {
            return request.get()
                    .header(TraceHeaders.CORRELATION_ID, TraceHeaders.correlationId())
                    .header(TraceHeaders.TRACEPARENT, TraceHeaders.traceparent())
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange((req, res) -> {
                        int status = res.getStatusCode().value();
                        if (status < 200 || status > 299) {
                            throw NeighbourException.forStatus(status, what);
                        }
                        byte[] body = res.getBody().readNBytes(maxBytes + 1);
                        if (body.length > maxBytes) {
                            throw new NeighbourException(Kind.PERMANENT, status, what + ": answer too large");
                        }
                        return body.length == 0 ? null : JSON.readTree(body);
                    });
        } catch (NeighbourException e) {
            throw e;
        } catch (ResourceAccessException e) {
            throw new NeighbourException(Kind.TRANSIENT, 0, what + ": " + e.getMessage(), e);
        } catch (RestClientException | tools.jackson.core.JacksonException e) {
            throw new NeighbourException(Kind.PERMANENT, 0, what + ": malformed answer", e);
        }
    }

    static String bearer(String token) {
        return "Bearer " + token;
    }

    static final String AUTHORIZATION = HttpHeaders.AUTHORIZATION;

    static NeighbourException malformed(String what) {
        return new NeighbourException(Kind.PERMANENT, 200, what + ": answer does not match the contract");
    }

    static String text(JsonNode node, String member) {
        JsonNode value = node == null ? null : node.get(member);
        return value == null || value.isNull() ? null : value.asString();
    }
}
