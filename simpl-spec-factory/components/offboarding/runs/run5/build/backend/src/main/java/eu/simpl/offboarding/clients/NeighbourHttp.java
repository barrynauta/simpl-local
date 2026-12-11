package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.support.Ctx;
import eu.simpl.offboarding.support.Settings;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * HTTP calls to the neighbours of the governance authority agent with the timeouts and retries of E107/D133:
 * retried on the given statuses, a timeout or a connection error, after the waits of OFFBOARDING_RETRY_WAITS,
 * always within the deadline of the attempt.
 */
@Component
public class NeighbourHttp {
  public static final Set<Integer> NEIGHBOUR_RETRY = Set.of(503, 504);
  public static final Set<Integer> CHECK_RETRY = Set.of(502, 503, 504);

  public record Resp(int status, String body) {
    public boolean ok() {
      return status >= 200 && status < 300;
    }
  }

  private final HttpClient client;
  private final Settings settings;

  public NeighbourHttp(Settings settings) {
    this.settings = settings;
    this.client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
        .connectTimeout(settings.callTimeout).followRedirects(HttpClient.Redirect.NEVER).build();
  }

  /** Sends with retries; returns the last answer, or throws Unavailable when no answer came at all. */
  public Resp send(String method, String url, String token, String jsonBody, Map<String, String> headers,
      Ctx ctx, Instant deadline, Set<Integer> retryOn) {
    int tries = settings.retryWaits.size() + 1;
    Resp last = null;
    String failure = null;
    for (int i = 0; i < tries; i++) {
      if (i > 0 && !sleep(settings.retryWaits.get(i - 1), deadline)) {
        break;
      }
      Duration timeout = remaining(deadline);
      if (timeout == null) {
        break;
      }
      try {
        last = once(method, url, token, jsonBody, headers, ctx, timeout);
        failure = null;
        if (!retryOn.contains(last.status())) {
          return last;
        }
      } catch (IOException e) {
        failure = e instanceof HttpTimeoutException ? "timeout" : "connection failure";
        last = null;
      }
    }
    if (last != null) {
      return last;
    }
    if (failure == null) {
      throw new DeadlineExceeded();
    }
    throw new Unavailable(failure + " on " + method + " " + safe(url));
  }

  private Resp once(String method, String url, String token, String jsonBody, Map<String, String> headers,
      Ctx ctx, Duration timeout) throws IOException {
    HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(timeout)
        .header("Accept", "application/json");
    if (token != null) {
      b.header("Authorization", "Bearer " + token);
    }
    if (ctx != null) {
      b.header("X-Correlation-Id", ctx.correlationId());
      if (ctx.traceparent() != null) {
        b.header("traceparent", ctx.traceparent());
      }
    }
    if (headers != null) {
      headers.forEach(b::header);
    }
    if (jsonBody != null) {
      b.header("Content-Type", "application/json");
      b.method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
    } else {
      b.method(method, HttpRequest.BodyPublishers.noBody());
    }
    try {
      HttpResponse<String> r = client.send(b.build(), HttpResponse.BodyHandlers.ofString());
      return new Resp(r.statusCode(), r.body());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException("interrupted");
    }
  }

  /** Time left for one call: the call timeout, cut to the deadline; null when the deadline has passed. */
  public Duration remaining(Instant deadline) {
    Duration left = Duration.between(Instant.now(), deadline);
    if (left.toMillis() < 50) {
      return null;
    }
    return left.compareTo(settings.callTimeout) < 0 ? left : settings.callTimeout;
  }

  static boolean sleep(Duration wait, Instant deadline) {
    if (Instant.now().plus(wait).isAfter(deadline)) {
      return false;
    }
    try {
      Thread.sleep(wait.toMillis());
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  private static String safe(String url) {
    int q = url.indexOf('?');
    return q < 0 ? url : url.substring(0, q);
  }
}
