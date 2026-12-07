package eu.simpl.offboarding.client;

import eu.simpl.offboarding.web.Filters;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** The framework HTTP client for the governance authority neighbours, with time limits (E110, E107). */
@Component
public class Http {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .version(HttpClient.Version.HTTP_1_1).build();
    private final JsonMapper mapper;

    public Http(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /** An answer: status and the body parsed as JSON when it is JSON, else null. */
    public record Reply(int status, JsonNode body) {
        public boolean ok() {
            return status >= 200 && status < 300;
        }
    }

    /** A call that got no answer (timeout, connection failure). */
    public static class NoAnswer extends RuntimeException {
        public NoAnswer(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public Reply send(String method, String url, String bearer, Object body, Duration timeout,
                      Map<String, String> headers) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(positive(timeout))
                .header("Accept", "application/json")
                .header(Filters.CORRELATION_HEADER, Filters.correlationId());
        if (bearer != null) {
            b.header("Authorization", "Bearer " + bearer);
        }
        headers.forEach(b::header);
        if (body != null) {
            b.header("Content-Type", "application/json");
            b.method(method, HttpRequest.BodyPublishers.ofByteArray(mapper.writeValueAsBytes(body)));
        } else {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        }
        try {
            HttpResponse<byte[]> r = client.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
            return new Reply(r.statusCode(), parse(r.body()));
        } catch (IOException e) {
            throw new NoAnswer(e.getClass().getSimpleName() + " on " + method + " " + url, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NoAnswer("Interrupted on " + method + " " + url, e);
        }
    }

    public String form(String url, String form, Duration timeout) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(positive(timeout))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header(Filters.CORRELATION_HEADER, Filters.correlationId())
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        try {
            HttpResponse<byte[]> r = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
            JsonNode node = parse(r.body());
            if (r.statusCode() != 200 || node == null || !node.hasNonNull("access_token")) {
                throw new NoAnswer("Token endpoint answered " + r.statusCode(), null);
            }
            return node.get("access_token").asString();
        } catch (IOException e) {
            throw new NoAnswer("Token endpoint not reachable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NoAnswer("Interrupted", e);
        }
    }

    private JsonNode parse(byte[] body) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            return mapper.readTree(body);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Duration positive(Duration d) {
        return d.isNegative() || d.isZero() ? Duration.ofMillis(1) : d;
    }
}
