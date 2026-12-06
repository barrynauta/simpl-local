package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.observability.CallContext;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Calls to the neighbours on the governance authority agent (Identity Provider, Catalogue, Onboarding,
 * Users and Roles, the token endpoint) with the time limit per call (E107) and the bounded retry for transient
 * failures (D133, C7), always within the deadline of the attempt. Sends X-Correlation-Id and traceparent.
 */
@Component
public class NeighbourHttp {

    /** Status codes retried for the checks (C7). */
    public static final Set<Integer> CHECK_RETRY = Set.of(502, 503, 504);
    /** Status codes retried for neighbour writes and reads (D133). */
    public static final Set<Integer> WRITE_RETRY = Set.of(503, 504);
    /** Status of a reply when no HTTP answer came (timeout, connection error). */
    public static final int NO_ANSWER = -1;

    private final HttpClient client;
    private final Duration callTimeout;
    private final List<Duration> waits;

    public NeighbourHttp(OffboardingProperties props) {
        this.callTimeout = props.callTimeout();
        this.waits = props.retryWaits();
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(props.callTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /** One HTTP answer, or NO_ANSWER. */
    public record Reply(int status, String body) {
        public boolean ok() {
            return status >= 200 && status < 300;
        }
    }

    /** A request to send. */
    public record Call(String method, URI uri, String bearer, String jsonBody, Map<String, String> headers, String formBody) {
        public static Call get(URI uri, String bearer) {
            return new Call("GET", uri, bearer, null, Map.of(), null);
        }
    }

    /** Sends the call, retrying transient failures with the configured waits while the deadline allows. */
    public Reply send(Call call, Deadline deadline, Set<Integer> retryOn) {
        Reply reply = new Reply(NO_ANSWER, null);
        for (int attempt = 0; attempt <= waits.size(); attempt++) {
            if (attempt > 0) {
                Duration wait = waits.get(attempt - 1);
                if (deadline.remaining().compareTo(wait) <= 0 || !sleep(wait)) {
                    return reply;
                }
            }
            reply = once(call, deadline);
            boolean transientFailure = reply.status() == NO_ANSWER || retryOn.contains(reply.status());
            if (!transientFailure) {
                return reply;
            }
        }
        return reply;
    }

    /** Sends the call once. */
    public Reply once(Call call, Deadline deadline) {
        Duration timeout = deadline.cap(callTimeout);
        if (timeout.isZero() || timeout.isNegative()) {
            return new Reply(NO_ANSWER, null);
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder(call.uri()).timeout(timeout)
                .header("Accept", "application/json")
                .header(CallContext.CORRELATION_HEADER, CallContext.correlationId())
                .header(CallContext.TRACEPARENT, CallContext.outgoingTraceparent());
        if (call.bearer() != null) {
            builder.header("Authorization", "Bearer " + call.bearer());
        }
        call.headers().forEach(builder::header);
        if (call.formBody() != null) {
            builder.header("Content-Type", "application/x-www-form-urlencoded");
            builder.method(call.method(), HttpRequest.BodyPublishers.ofString(call.formBody(), StandardCharsets.UTF_8));
        } else if (call.jsonBody() != null) {
            builder.header("Content-Type", "application/json");
            builder.method(call.method(), HttpRequest.BodyPublishers.ofString(call.jsonBody(), StandardCharsets.UTF_8));
        } else {
            builder.method(call.method(), HttpRequest.BodyPublishers.noBody());
        }
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Reply(response.statusCode(), response.body());
        } catch (IOException e) {
            return new Reply(NO_ANSWER, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Reply(NO_ANSWER, null);
        }
    }

    static boolean sleep(Duration wait) {
        try {
            Thread.sleep(wait.toMillis());
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
