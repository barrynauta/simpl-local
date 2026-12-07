package eu.simpl.offboarding.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Thin wrapper over the JDK HTTP client for the governance authority side neighbours (E110). */
@Component
public class Http {
    /** Answer of one call; status 0 means no answer (timeout or connection failure). */
    public record Resp(int status, JsonNode body, boolean timeout) {
        public boolean ok() {
            return status >= 200 && status < 300;
        }

        public boolean transientFailure() {
            return status == 0 || status == 502 || status == 503 || status == 504;
        }
    }

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final ObjectMapper json;

    public Http(ObjectMapper json) {
        this.json = json;
    }

    public ObjectMapper json() {
        return json;
    }

    public Resp send(String method, String url, String bearer, Object body, Duration timeout,
                     Map<String, String> headers) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(timeout)
                    .header("Accept", "application/json");
            if (bearer != null) {
                b.header("Authorization", "Bearer " + bearer);
            }
            if (headers != null) {
                headers.forEach(b::header);
            }
            if (body == null) {
                b.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                String s = body instanceof String str ? str : json.writeValueAsString(body);
                b.header("Content-Type", body instanceof String ? "application/x-www-form-urlencoded"
                        : "application/json");
                b.method(method, HttpRequest.BodyPublishers.ofString(s));
            }
            HttpResponse<String> r = client.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Resp(r.statusCode(), parse(r.body()), false);
        } catch (HttpTimeoutException e) {
            return new Resp(0, null, true);
        } catch (IOException e) {
            return new Resp(0, null, false);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Resp(0, null, true);
        }
    }

    private JsonNode parse(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return json.readTree(s);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
