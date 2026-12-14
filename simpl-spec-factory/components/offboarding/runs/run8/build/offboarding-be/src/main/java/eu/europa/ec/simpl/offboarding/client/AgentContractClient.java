package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.AddressGuard;
import eu.europa.ec.simpl.offboarding.domain.AgentAnswer;
import eu.europa.ec.simpl.offboarding.domain.CircuitBreaker;
import eu.europa.ec.simpl.offboarding.domain.CredentialIdFunction;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.cert.Certificate;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSession;
import lombok.extern.log4j.Log4j2;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.util.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The contract check on a participant agent over Tier 2 mTLS (I10, AD-25, C5 to C7, D126, D147): the host name
 * and its addresses are checked before the call and the call goes to the checked address; the answering server
 * certificate must be one of the participant's credentials; timeouts, connection errors, 502, 503 and 504 are
 * retried; the per-agent circuit breaker counts failures after the retries. No Authorization header is sent.
 */
@Log4j2
public class AgentContractClient implements SimplHttpClientAdapter {

    private static final Set<String> FIELDS = Set.of("agreements", "negotiations", "countedAt");
    private static final int MAX_ANSWER_BYTES = 64 * 1024;

    private enum Kind {
        OK,
        TRANSIENT,
        FAILURE,
        REFUSED
    }

    private record Try(Kind kind, int status, String body, String serverCredentialId) {}

    private final CloseableHttpClient client;
    private final PinnedDnsResolver dns;
    private final AddressGuard guard;
    private final CircuitBreaker breaker;
    private final RetryPolicy retry;
    private final int port;
    private final String path;
    private final RetryPolicy.Sleeper sleeper;

    public AgentContractClient(
            CloseableHttpClient client,
            PinnedDnsResolver dns,
            AddressGuard guard,
            CircuitBreaker breaker,
            RetryPolicy retry,
            int port,
            String path,
            RetryPolicy.Sleeper sleeper) {
        this.client = client;
        this.dns = dns;
        this.guard = guard;
        this.breaker = breaker;
        this.retry = retry;
        this.port = port;
        this.path = path;
        this.sleeper = sleeper;
    }

    @Override
    public AgentAnswer activeContracts(String host, Set<String> trustedCredentialIds, Deadline deadline) {
        if (!guard.hostAllowed(host)) {
            log.warn("Agent {} not called: host name not under an allowed suffix", host);
            return AgentAnswer.notPossible();
        }
        if (breaker.isOpen(host)) {
            log.warn("Agent {} not called: circuit breaker open", host);
            return AgentAnswer.notPossible();
        }
        if (!pinCheckedAddresses(host)) {
            return AgentAnswer.notPossible();
        }
        return callWithRetries(host, trustedCredentialIds, deadline);
    }

    /** Name resolution of the agent host; replaceable in tests. */
    interface Resolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private Resolver resolver = InetAddress::getAllByName;

    void resolver(Resolver resolver) {
        this.resolver = resolver;
    }

    private boolean pinCheckedAddresses(String host) {
        InetAddress[] addresses;
        try {
            addresses = resolver.resolve(host);
        } catch (UnknownHostException e) {
            log.warn("Agent {} not called: host name does not resolve", host);
            return false;
        }
        for (InetAddress address : addresses) {
            if (!guard.addressAllowed(address)) {
                log.warn("Agent {} not called: address {} is in a blocked range", host, address.getHostAddress());
                return false;
            }
        }
        dns.pin(host, addresses);
        return true;
    }

    private AgentAnswer callWithRetries(String host, Set<String> trusted, Deadline deadline) {
        List<Duration> waits = retry.waits();
        for (int attempt = 0; attempt <= waits.size(); attempt++) {
            if (attempt > 0 && !sleep(waits.get(attempt - 1), deadline)) {
                break;
            }
            if (deadline.expired()) {
                break;
            }
            Try result = once(host, deadline.cap(retry.callTimeout()));
            switch (result.kind()) {
                case OK -> {
                    return accept(host, result, trusted);
                }
                case FAILURE -> {
                    breaker.recordFailure(host);
                    log.warn("Agent {} check not possible: answer {}", host, result.status());
                    return AgentAnswer.notPossible();
                }
                case REFUSED -> {
                    log.warn("Agent {} check not possible: answer {}", host, result.status());
                    return AgentAnswer.notPossible();
                }
                default -> log.info("Agent {} gave a transient error ({}), try {}", host, result.status(), attempt);
            }
        }
        breaker.recordFailure(host);
        log.warn("Agent {} check not possible: no answer within the retries or the deadline", host);
        return AgentAnswer.notPossible();
    }

    private AgentAnswer accept(String host, Try result, Set<String> trusted) {
        if (result.serverCredentialId() == null || !trusted.contains(result.serverCredentialId())) {
            log.warn("Agent {} not trusted: its server certificate is not a credential of the participant", host);
            return AgentAnswer.notPossible();
        }
        breaker.recordSuccess(host);
        JsonNode node;
        try {
            node = JsonAnswers.parse(result.body());
        } catch (NeighbourUnavailableException e) {
            log.warn("Agent {} answer is not valid JSON", host);
            return AgentAnswer.notPossible();
        }
        boolean valid = JsonAnswers.onlyFields(node, FIELDS)
                && JsonAnswers.nonNegativeInt(node, "agreements")
                && JsonAnswers.nonNegativeInt(node, "negotiations")
                && JsonAnswers.dateTime(node, "countedAt");
        if (!valid) {
            log.warn("Agent {} answer does not match ActiveContractSummary", host);
            return AgentAnswer.notPossible();
        }
        return AgentAnswer.count(
                node.get("agreements").asInt(), node.get("negotiations").asInt());
    }

    private Try once(String host, Duration timeout) {
        HttpGet get = new HttpGet("https://" + host + ":" + port + path);
        get.setConfig(RequestConfig.custom()
                .setResponseTimeout(Timeout.of(timeout))
                .setConnectionRequestTimeout(Timeout.ofSeconds(2))
                .setRedirectsEnabled(false)
                .build());
        get.setHeader("Accept", "application/json");
        String correlationId = CallContext.correlationId();
        if (correlationId != null) {
            get.setHeader(CallContext.CORRELATION_HEADER, correlationId);
        }
        get.setHeader(CallContext.TRACEPARENT_HEADER, CallContext.outgoingTraceparent());
        HttpClientContext context = HttpClientContext.create();
        try {
            return client.execute(get, context, response -> {
                int status = response.getCode();
                String body = response.getEntity() == null
                        ? ""
                        : EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8, MAX_ANSWER_BYTES + 1);
                if (body.length() > MAX_ANSWER_BYTES) {
                    return new Try(Kind.FAILURE, status, "", serverCredentialId(context.getSSLSession()));
                }
                return new Try(kindOf(status), status, body, serverCredentialId(context.getSSLSession()));
            });
        } catch (SSLException e) {
            log.warn("TLS with agent {} failed: {}", host, e.getMessage());
            return new Try(Kind.FAILURE, 0, null, null);
        } catch (IOException e) {
            return new Try(Kind.TRANSIENT, 0, null, null);
        }
    }

    private static Kind kindOf(int status) {
        if (status == 200) {
            return Kind.OK;
        }
        if (status == 502 || status == 503 || status == 504) {
            return Kind.TRANSIENT;
        }
        return status >= 500 ? Kind.FAILURE : Kind.REFUSED;
    }

    static String serverCredentialId(SSLSession session) {
        if (session == null) {
            return null;
        }
        try {
            Certificate[] chain = session.getPeerCertificates();
            return chain.length == 0 ? null : CredentialIdFunction.of(chain[0].getPublicKey());
        } catch (SSLPeerUnverifiedException e) {
            return null;
        }
    }

    private boolean sleep(Duration wait, Deadline deadline) {
        if (deadline.remaining().compareTo(wait) <= 0) {
            return false;
        }
        try {
            sleeper.sleep(wait);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
