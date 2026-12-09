package eu.europa.ec.simpl.offboarding.client;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.security.cert.Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;

/**
 * Outbound HTTP on the JDK client with the time limits of E107: 10 seconds per call, two retries after 1 and 2 seconds
 * on a timeout, a connection failure, 502, 503 or 504 (C7, D133), never past the deadline of the attempt (M6).
 */
public class HttpCaller {
    public record Response(int status, String body, Certificate[] peer) {}

    private final HttpClient client;
    private final Duration callTimeout;
    private final List<Duration> waits;

    public HttpCaller(HttpClient client, Duration callTimeout, List<Duration> waits) {
        this.client = client;
        this.callTimeout = callTimeout;
        this.waits = waits;
    }

    public Response call(
            String method, URI uri, Map<String, String> headers, String body, CallContext ctx, boolean retry)
            throws CallFailure {
        int attempt = 0;
        while (true) {
            CallFailure failure = null;
            Response response = null;
            try {
                response = once(method, uri, headers, body, ctx);
            } catch (CallFailure f) {
                failure = f;
            }
            boolean retryable = failure != null
                    ? failure.retryable()
                    : response.status() == 502 || response.status() == 503 || response.status() == 504;
            if (!retry || !retryable || attempt >= waits.size()) {
                if (failure != null) {
                    throw failure;
                }
                return response;
            }
            Duration wait = waits.get(attempt);
            if (ctx.deadline() != null && Instant.now().plus(wait).isAfter(ctx.deadline())) {
                if (failure != null) {
                    throw failure;
                }
                return response;
            }
            sleep(wait);
            attempt++;
        }
    }

    Response once(String method, URI uri, Map<String, String> headers, String body, CallContext ctx)
            throws CallFailure {
        Duration timeout = callTimeout;
        if (ctx.deadline() != null) {
            Duration left = Duration.between(Instant.now(), ctx.deadline());
            if (left.isNegative() || left.isZero() || left.toMillis() < 50) {
                throw new CallFailure(CallFailure.Kind.DEADLINE, "deadline reached", null);
            }
            if (left.compareTo(timeout) < 0) {
                timeout = left;
            }
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(uri).timeout(timeout);
        headers.forEach(b::header);
        if (ctx.correlationId() != null) {
            b.header("X-Correlation-Id", ctx.correlationId());
        }
        if (ctx.traceparent() != null) {
            b.header("traceparent", ctx.traceparent());
        }
        HttpRequest.BodyPublisher pub =
                body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body);
        if (body != null) {
            b.header("Content-Type", "application/json");
        }
        b.method(method, pub);
        try {
            HttpResponse<String> r = client.send(b.build(), HttpResponse.BodyHandlers.ofString());
            Optional<SSLSession> ssl = r.sslSession();
            Certificate[] peer = null;
            if (ssl.isPresent()) {
                peer = ssl.get().getPeerCertificates();
            }
            return new Response(r.statusCode(), r.body(), peer);
        } catch (HttpConnectTimeoutException e) {
            throw new CallFailure(CallFailure.Kind.CONNECT, "connect timeout", e);
        } catch (HttpTimeoutException e) {
            throw new CallFailure(CallFailure.Kind.TIMEOUT, "timeout", e);
        } catch (SSLException e) {
            throw new CallFailure(CallFailure.Kind.TLS, "tls failure", e);
        } catch (ConnectException | UnresolvedAddressException e) {
            throw new CallFailure(CallFailure.Kind.CONNECT, "connection failure", e);
        } catch (IOException e) {
            Throwable c = e.getCause();
            if (c instanceof SSLException) {
                throw new CallFailure(CallFailure.Kind.TLS, "tls failure", e);
            }
            throw new CallFailure(CallFailure.Kind.CONNECT, "i/o failure", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CallFailure(CallFailure.Kind.OTHER, "interrupted", e);
        } catch (IllegalArgumentException e) {
            throw new CallFailure(CallFailure.Kind.OTHER, "bad request", e);
        }
    }

    private static void sleep(Duration d) throws CallFailure {
        try {
            Thread.sleep(d.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CallFailure(CallFailure.Kind.OTHER, "interrupted", e);
        }
    }
}
