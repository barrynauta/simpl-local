package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.OffboardingProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Plain JSON over HTTP to the governance authority side neighbours (JDK HTTP client, E110). */
@Component
public class HttpJson {

    /** An answer: status and body. Status -1 means no answer (timeout or connection failure). */
    public record Answer(int status, String body) {
        public boolean ok() {
            return status == 200;
        }

        public boolean noAnswer() {
            return status < 0;
        }
    }

    private final HttpClient client;
    private final Duration timeout;

    public HttpJson(OffboardingProperties props) {
        this.timeout = props.callTimeout();
        this.client = HttpClient.newBuilder().connectTimeout(props.callTimeout())
                .followRedirects(HttpClient.Redirect.NEVER).version(HttpClient.Version.HTTP_1_1).build();
    }

    public Answer get(String url, String bearer, Map<String, String> headers) {
        HttpRequest.Builder b = base(url, bearer, headers).GET();
        return send(b.build());
    }

    public Answer send(String method, String url, String bearer, String jsonBody, Map<String, String> headers) {
        HttpRequest.Builder b = base(url, bearer, headers).header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
        return send(b.build());
    }

    public Answer postForm(String url, String form) {
        HttpRequest r = HttpRequest.newBuilder(URI.create(url)).timeout(timeout)
                .header("Content-Type", "application/x-www-form-urlencoded").header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        return send(r);
    }

    private HttpRequest.Builder base(String url, String bearer, Map<String, String> headers) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(timeout)
                .header("Accept", "application/json");
        if (bearer != null) {
            b.header("Authorization", "Bearer " + bearer);
        }
        if (headers != null) {
            headers.forEach(b::header);
        }
        return b;
    }

    private Answer send(HttpRequest request) {
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return new Answer(response.statusCode(), response.body());
        } catch (HttpTimeoutException e) {
            return new Answer(-1, "timeout");
        } catch (IOException e) {
            return new Answer(-1, "connection");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Answer(-1, "interrupted");
        }
    }

    /** Maps an answer to a retry outcome: transient on no answer or 502/503/504. */
    public static <T> Calls.Outcome<T> failure(Answer a) {
        if (a.noAnswer() || Calls.transientStatus(a.status())) {
            return new Calls.Transient<>("status " + a.status());
        }
        return new Calls.Permanent<>("status " + a.status());
    }
}
