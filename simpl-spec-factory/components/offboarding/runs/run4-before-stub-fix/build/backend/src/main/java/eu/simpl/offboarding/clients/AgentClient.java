package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.CheckRules.AgentAnswer;
import eu.simpl.offboarding.domain.CheckRules.Counted;
import eu.simpl.offboarding.domain.CheckRules.NotPossible;
import eu.simpl.offboarding.domain.CredentialIds;
import eu.simpl.offboarding.domain.HostPolicy;
import eu.simpl.offboarding.observability.CallContext;
import eu.simpl.offboarding.observability.Json;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.SystemDefaultDnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.client5.http.ssl.HostnameVerificationPolicy;
import org.apache.hc.client5.http.ssl.HttpsSupport;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.util.Timeout;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * The contract check call to a participant agent (I10, OFFB-5, OFFB-7, AD-25): host name and address checked
 * first (no call, no retry when refused), then GET https://{tier2Fqdn}/contract/v1/activeContractSummary over
 * mutual TLS with the governance authority's credential, connecting to the checked address only. The server
 * certificate must be one of the participant's credentials. Retries only timeouts, connection failures and
 * 502, 503, 504; a per-agent circuit breaker keyed by tier2Fqdn counts failed calls after their retries (D126).
 * No Authorization header and no correlation header goes to the agent (m4, AD-18).
 */
@Component
public class AgentClient {

    private static final Set<String> MEMBERS = Set.of("agreements", "negotiations", "countedAt");

    private final OffboardingProperties props;
    private final HostPolicy policy;
    private final CircuitBreakerRegistry breakers;
    private final Map<String, InetAddress[]> pinned = new ConcurrentHashMap<>();
    private final CloseableHttpClient client;

    public AgentClient(OffboardingProperties props, SslBundles bundles) {
        this.props = props;
        List<String> blocked = new ArrayList<>(props.blockedAddressRanges());
        blocked.addAll(props.ownAddressRanges());
        this.policy = new HostPolicy(props.allowedAgentSuffixes(), blocked);
        this.breakers = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(props.breakerFailures())
                .minimumNumberOfCalls(props.breakerFailures())
                .failureRateThreshold(100f)
                .waitDurationInOpenState(props.breakerOpen())
                .permittedNumberOfCallsInHalfOpenState(1)
                .build());
        this.client = buildClient(bundles.getBundle("agents").createSslContext(), props.callTimeout());
    }

    private CloseableHttpClient buildClient(SSLContext ssl, Duration timeout) {
        DnsResolver resolver = new DnsResolver() {
            @Override
            public InetAddress[] resolve(String host) throws UnknownHostException {
                InetAddress[] addresses = pinned.get(host.toLowerCase(java.util.Locale.ROOT));
                if (addresses == null) {
                    throw new UnknownHostException("Host not checked: " + host);
                }
                return addresses;
            }

            @Override
            public String resolveCanonicalHostname(String host) {
                return host;
            }
        };
        var manager = PoolingHttpClientConnectionManagerBuilder.create()
                .setDnsResolver(resolver)
                .setTlsSocketStrategy(new DefaultClientTlsStrategy(ssl, HostnameVerificationPolicy.CLIENT, HttpsSupport.getDefaultHostnameVerifier()))
                .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(Timeout.of(timeout)).setSocketTimeout(Timeout.of(timeout)).build())
                .setMaxConnTotal(100).setMaxConnPerRoute(5)
                .build();
        return HttpClients.custom().setConnectionManager(manager)
                .setConnectionReuseStrategy((request, response, context) -> false)
                .disableAutomaticRetries().disableRedirectHandling().disableCookieManagement()
                .setUserAgent("offboarding-be").build();
    }

    /** Kinds of ending of one logical call. */
    enum Kind { COUNTED, REFUSED_BEFORE_CALL, INVALID_ANSWER, SERVER_ERROR, TLS_FAILURE, NO_ANSWER }

    record Attempt(Kind kind, Counted counted, String cause) {
    }

    /** Asks one agent; never throws. */
    public AgentAnswer ask(String host, Set<String> trustedCredentialIds, Deadline deadline) {
        if (!policy.hostAllowed(host)) {
            return new NotPossible("host name not under an allowed suffix");
        }
        CircuitBreaker breaker = breakers.circuitBreaker(host);
        if (!breaker.tryAcquirePermission()) {
            return new NotPossible("circuit breaker open");
        }
        long start = System.nanoTime();
        Attempt attempt = callWithRetries(host, trustedCredentialIds, deadline);
        long took = System.nanoTime() - start;
        switch (attempt.kind()) {
            case REFUSED_BEFORE_CALL -> breaker.releasePermission();
            case TLS_FAILURE, NO_ANSWER, SERVER_ERROR -> breaker.onError(took, TimeUnit.NANOSECONDS, new IOException(attempt.cause()));
            default -> breaker.onSuccess(took, TimeUnit.NANOSECONDS);
        }
        return attempt.kind() == Kind.COUNTED ? attempt.counted() : new NotPossible(attempt.cause());
    }

    Attempt callWithRetries(String host, Set<String> trusted, Deadline deadline) {
        List<Duration> waits = props.retryWaits();
        Attempt attempt = new Attempt(Kind.NO_ANSWER, null, "no time left");
        for (int i = 0; i <= waits.size(); i++) {
            if (i > 0 && (deadline.remaining().compareTo(waits.get(i - 1)) <= 0 || !NeighbourHttp.sleep(waits.get(i - 1)))) {
                return attempt;
            }
            attempt = once(host, trusted, deadline);
            boolean retry = attempt.kind() == Kind.NO_ANSWER
                    || (attempt.kind() == Kind.SERVER_ERROR && attempt.cause().startsWith("transient"));
            if (!retry) {
                return attempt;
            }
        }
        return attempt;
    }

    Attempt once(String host, Set<String> trusted, Deadline deadline) {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            return new Attempt(Kind.NO_ANSWER, null, "host name not resolved");
        }
        if (!policy.addressesAllowed(addresses)) {
            return new Attempt(Kind.REFUSED_BEFORE_CALL, null, "address not allowed");
        }
        pinned.put(host.toLowerCase(java.util.Locale.ROOT), addresses);
        Duration timeout = deadline.cap(props.callTimeout());
        if (timeout.isZero()) {
            return new Attempt(Kind.NO_ANSWER, null, "no time left");
        }
        HttpGet get = new HttpGet("https://" + host + props.agentPath());
        get.setConfig(RequestConfig.custom().setResponseTimeout(Timeout.of(timeout))
                .setConnectionRequestTimeout(Timeout.of(timeout)).build());
        get.setHeader("Accept", "application/json");
        get.setHeader(CallContext.TRACEPARENT, CallContext.outgoingTraceparent());
        HttpClientContext context = HttpClientContext.create();
        try {
            return client.execute(get, context, response -> {
                if (!trusted.contains(peerCredentialId(context.getSSLSession()))) {
                    return new Attempt(Kind.INVALID_ANSWER, null, "server certificate is not a credential of the participant");
                }
                int code = response.getCode();
                String body = response.getEntity() == null ? null : EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                return interpret(code, body);
            });
        } catch (SSLException e) {
            return new Attempt(Kind.TLS_FAILURE, null, "TLS handshake failed");
        } catch (IOException e) {
            return new Attempt(Kind.NO_ANSWER, null, "no answer: " + e.getClass().getSimpleName());
        }
    }

    static Attempt interpret(int code, String body) {
        if (code == 502 || code == 503 || code == 504) {
            return new Attempt(Kind.SERVER_ERROR, null, "transient " + code);
        }
        if (code >= 500) {
            return new Attempt(Kind.SERVER_ERROR, null, "answer " + code);
        }
        if (code != 200) {
            return new Attempt(Kind.INVALID_ANSWER, null, "answer " + code);
        }
        Counted counted = parseSummary(Json.parse(body));
        return counted == null ? new Attempt(Kind.INVALID_ANSWER, null, "body does not match ActiveContractSummary")
                : new Attempt(Kind.COUNTED, counted, "ok");
    }

    static Counted parseSummary(JsonNode node) {
        if (node == null || !node.isObject() || node.size() != MEMBERS.size()) {
            return null;
        }
        JsonNode agreements = node.get("agreements");
        JsonNode negotiations = node.get("negotiations");
        JsonNode countedAt = node.get("countedAt");
        if (agreements == null || negotiations == null || countedAt == null || !countedAt.isString()
                || !agreements.isIntegralNumber() || !negotiations.isIntegralNumber()
                || !agreements.canConvertToInt() || !negotiations.canConvertToInt()
                || agreements.asInt() < 0 || negotiations.asInt() < 0) {
            return null;
        }
        return new Counted(agreements.asInt(), negotiations.asInt());
    }

    static String peerCredentialId(SSLSession session) {
        if (session == null) {
            return null;
        }
        try {
            Certificate[] chain = session.getPeerCertificates();
            return chain.length > 0 && chain[0] instanceof X509Certificate x509 ? CredentialIds.of(x509) : null;
        } catch (javax.net.ssl.SSLPeerUnverifiedException e) {
            return null;
        }
    }

    /** Test hook for DNS-free unit tests: the resolver used before a call. */
    static InetAddress[] systemResolve(String host) throws UnknownHostException {
        return SystemDefaultDnsResolver.INSTANCE.resolve(host);
    }
}
