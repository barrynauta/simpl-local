package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.support.TraceContext;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Sends one call to DOME with the Simpl HTTP client, within a time limit, and measures it. */
class DomeCalls {

    /** DOME answers above this size are not read (D10). */
    static final long MAX_ANSWER_BYTES = 5L * 1024 * 1024;

    private static final Logger LOG = LoggerFactory.getLogger(DomeCalls.class);
    private static final int SERVER_ERROR = 500;

    private final OkHttpClient client;
    private final Map<DomeChannel, Duration> timeouts;
    private final DomeMetrics metrics;

    DomeCalls(OkHttpClient client, Map<DomeChannel, Duration> timeouts, DomeMetrics metrics) {
        this.client = client;
        this.timeouts = timeouts;
        this.metrics = metrics;
    }

    /**
     * Sends the call.
     *
     * @throws DomeException.Technical without an answer, or with an answer 5xx: these count as failures for the circuit
     */
    DomeAnswer send(DomeChannel channel, DomeRequest request) {
        long start = System.nanoTime();
        try (Response response = clientFor(channel).newCall(toHttp(request)).execute()) {
            String body = read(response);
            DomeAnswer answer = new DomeAnswer(response.code(), body, response.header("X-Total-Count"));
            metrics.answered(request.operation(), answer.status(), System.nanoTime() - start);
            if (!answer.isSuccessful()) {
                logError(request, answer);
            }
            if (answer.status() >= SERVER_ERROR) {
                throw new DomeException.Technical(answer.status(), DomeErrors.reason(body));
            }
            return answer;
        } catch (IOException e) {
            boolean timeout = e instanceof InterruptedIOException;
            metrics.notAnswered(request.operation(), timeout, System.nanoTime() - start);
            LOG.warn("DOME gave no answer to {}", request, e);
            throw new DomeException.Technical(
                    timeout ? "DOME did not answer in time" : "the connection to DOME failed", e);
        }
    }

    private OkHttpClient clientFor(DomeChannel channel) {
        long millis = timeouts.get(channel).toMillis();
        return client.newBuilder()
                .callTimeout(millis, TimeUnit.MILLISECONDS)
                .connectTimeout(millis, TimeUnit.MILLISECONDS)
                .readTimeout(millis, TimeUnit.MILLISECONDS)
                .writeTimeout(millis, TimeUnit.MILLISECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .build();
    }

    private static Request toHttp(DomeRequest request) {
        RequestBody body = request.body() == null
                ? null
                : RequestBody.create(
                        request.body().content().getBytes(StandardCharsets.UTF_8),
                        MediaType.get(request.body().mediaType()));
        Request.Builder http = new Request.Builder()
                .url(request.url())
                .method(request.method(), body)
                .header("Accept", "application/json")
                .header(TraceContext.HEADER, TraceContext.outgoing());
        request.headers().forEach(http::header);
        return http.build();
    }

    /** Reads the body, or null when it is too large to be read. */
    private static String read(Response response) throws IOException {
        BufferedSource source = response.body().source();
        if (source.request(MAX_ANSWER_BYTES + 1)) {
            return null;
        }
        return source.readUtf8();
    }

    private static void logError(DomeRequest request, DomeAnswer answer) {
        LOG.atWarn()
                .addKeyValue("domeOperation", request.operation().label())
                .addKeyValue("domeStatus", answer.status())
                .addKeyValue("domeBody", DomeErrors.excerpt(answer.body()))
                .log("DOME answered {} to {}", answer.status(), request);
    }
}
