package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.AddressPolicy;
import eu.europa.ec.simpl.offboarding.domain.AgentResult;
import eu.europa.ec.simpl.offboarding.domain.CredentialIdFunction;
import eu.europa.ec.simpl.offboarding.service.Deadline;
import eu.europa.ec.simpl.offboarding.service.Ports;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.net.UnknownHostException;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.util.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The contract check at one participant agent (I10, AD-25): suffix and address check before any call, mTLS with the
 * governance authority's credential, no Authorization header, the server certificate bound to the participant's
 * credentials, retry of transient failures, a circuit breaker per tier2Fqdn (D126, D147).
 */
@Slf4j
public class AgentClient implements Ports.Agents {
    static final String WHAT = "getActiveContractSummary";
    private final CloseableHttpClient http;
    private final AddressPolicy policy;
    private final CircuitBreakerRegistry breakers;
    private final List<Duration> waits;
    private final Duration callTimeout;
    private final int port;
    private final String path;
    private final int maxBytes;

    public AgentClient(
            CloseableHttpClient http,
            AddressPolicy policy,
            CircuitBreakerRegistry breakers,
            List<Duration> waits,
            Duration callTimeout,
            int port,
            String path,
            int maxBytes) {
        this.http = http;
        this.policy = policy;
        this.breakers = breakers;
        this.waits = waits;
        this.callTimeout = callTimeout;
        this.port = port;
        this.path = path;
        this.maxBytes = maxBytes;
    }

    /** One try: its outcome, whether it may be retried, and whether it counts for the breaker. */
    record Try(AgentResult result, boolean retry, boolean breakerFailure) {}

    @Override
    public AgentResult activeContracts(String tier2Fqdn, Set<String> credentialIds, Deadline deadline) {
        String host = tier2Fqdn == null ? "" : tier2Fqdn.toLowerCase(Locale.ROOT);
        if (!policy.hostAllowed(host)) {
            return AgentResult.notPossible(host, "host not under an allowed suffix");
        }
        CircuitBreaker breaker = breakers.circuitBreaker(host);
        if (!breaker.tryAcquirePermission()) {
            return AgentResult.notPossible(host, "circuit breaker open");
        }
        Try last = once(host, credentialIds, deadline);
        int attempt = 0;
        while (last.retry() && attempt < waits.size() && deadline.remaining().compareTo(waits.get(attempt)) > 0) {
            sleep(waits.get(attempt++));
            last = once(host, credentialIds, deadline);
        }
        record(breaker, last);
        if (!last.result().possible()) {
            log.warn(
                    "contract check at {} not possible: {}", host, last.result().failure());
        }
        return last.result();
    }

    private static void record(CircuitBreaker breaker, Try last) {
        if (last.breakerFailure()) {
            breaker.onError(
                    0, TimeUnit.MILLISECONDS, new IOException(last.result().failure()));
        } else if (last.result().possible()) {
            breaker.onSuccess(0, TimeUnit.MILLISECONDS);
        } else {
            breaker.releasePermission();
        }
    }

    Try once(String host, Set<String> credentialIds, Deadline deadline) {
        Duration limit = deadline.forCall(callTimeout);
        if (limit.isZero()) {
            return new Try(AgentResult.notPossible(host, "deadline reached"), false, false);
        }
        HttpGet get = new HttpGet("https://" + host + (port == 443 ? "" : ":" + port) + path);
        get.setConfig(RequestConfig.custom()
                .setResponseTimeout(Timeout.of(limit))
                .setConnectionRequestTimeout(Timeout.of(limit))
                .build());
        get.setHeader(TraceHeaders.CORRELATION_ID, TraceHeaders.correlationId());
        get.setHeader(TraceHeaders.TRACEPARENT, TraceHeaders.traceparent());
        get.setHeader("Accept", "application/json");
        HttpClientContext context = HttpClientContext.create();
        try {
            return http.execute(get, context, response -> answer(host, credentialIds, response, context));
        } catch (BlockedAddressException e) {
            return new Try(AgentResult.notPossible(host, "address refused"), false, false);
        } catch (SSLException e) {
            return new Try(AgentResult.notPossible(host, "TLS failure: " + e.getMessage()), false, true);
        } catch (UnknownHostException e) {
            return new Try(AgentResult.notPossible(host, "host name not resolved"), true, true);
        } catch (IOException | RuntimeException e) {
            return new Try(AgentResult.notPossible(host, "connection failure: " + e), true, true);
        }
    }

    private Try answer(String host, Set<String> credentialIds, ClassicHttpResponse response, HttpClientContext ctx)
            throws IOException {
        if (!bound(ctx.getSSLSession(), credentialIds)) {
            return new Try(AgentResult.notPossible(host, "server certificate is not a credential of P"), false, false);
        }
        int status = response.getCode();
        if (status == 502 || status == 503 || status == 504) {
            return new Try(AgentResult.notPossible(host, "answered " + status), true, true);
        }
        if (status != 200) {
            return new Try(AgentResult.notPossible(host, "answered " + status), false, status >= 500);
        }
        try (InputStream body = response.getEntity().getContent()) {
            byte[] bytes = body.readNBytes(maxBytes + 1);
            if (bytes.length > maxBytes) {
                return new Try(AgentResult.notPossible(host, "answer too large"), false, false);
            }
            JsonNode json = HttpJson.JSON.readTree(bytes);
            return new Try(AgentResult.counted(host, Summaries.activeContracts(json, WHAT), 0), false, false);
        } catch (RuntimeException e) {
            return new Try(AgentResult.notPossible(host, "answer does not match the contract"), false, false);
        }
    }

    static boolean bound(SSLSession session, Set<String> credentialIds) {
        if (session == null) {
            return false;
        }
        try {
            Certificate[] chain = session.getPeerCertificates();
            return chain.length > 0
                    && chain[0] instanceof X509Certificate certificate
                    && credentialIds.contains(CredentialIdFunction.of(certificate));
        } catch (javax.net.ssl.SSLPeerUnverifiedException e) {
            return false;
        }
    }

    protected void sleep(Duration wait) {
        try {
            Thread.sleep(wait);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** The resolved address of an agent lies in a refused range. */
    public static class BlockedAddressException extends UnknownHostException {
        public BlockedAddressException(String message) {
            super(message);
        }
    }
}
