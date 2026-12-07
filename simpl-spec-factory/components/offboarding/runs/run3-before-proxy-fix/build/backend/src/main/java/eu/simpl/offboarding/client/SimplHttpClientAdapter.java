package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.AppClock;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.AddressPolicy;
import eu.simpl.offboarding.domain.CredentialIdFunction;
import eu.simpl.offboarding.web.Filters;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.client5.http.ssl.ClientTlsStrategyBuilder;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.util.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Calls the Contract Manager of a participant agent over Tier 2 mTLS (I10). Stands in for simpl-http-client, which
 * is not available in this build (REUSE.md): Apache HttpClient 5 with the governance authority's client certificate,
 * the address check before the call, the resolved address pinned (no second resolution), the binding of the server
 * certificate to the participant's credentials (AD-25), retries (A22) and a circuit breaker per tier2Fqdn (C28, D126).
 * No Authorization header is sent to participant hosts (m4).
 */
@Component
public class SimplHttpClientAdapter {
    private static final Logger LOG = LoggerFactory.getLogger(SimplHttpClientAdapter.class);
    private final OffboardingProperties props;
    private final AddressPolicy policy;
    private final AppClock clock;
    private final JsonMapper mapper;
    private final CircuitBreakerRegistry breakers;
    private final SSLContext ssl;

    public SimplHttpClientAdapter(OffboardingProperties props, AddressPolicy policy, AppClock clock,
                                  JsonMapper mapper) {
        this.props = props;
        this.policy = policy;
        this.clock = clock;
        this.mapper = mapper;
        this.breakers = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(props.breakerFailures()).minimumNumberOfCalls(props.breakerFailures())
                .failureRateThreshold(100).waitDurationInOpenState(props.breakerOpen())
                .permittedNumberOfCallsInHalfOpenState(1).build());
        this.ssl = TlsMaterial.sslContext(props.agentCa(), props.agentClientCert(), props.agentClientKey());
    }

    /** The active count of the agent, or null when the check could not be performed on it. */
    public Integer activeContracts(String host, Set<String> participantCredentialIds, Instant deadline) {
        if (!policy.hostAllowed(host)) {
            LOG.info("Agent host refused by the suffix check: {}", host);
            return null;
        }
        CircuitBreaker breaker = breakers.circuitBreaker(host);
        if (!breaker.tryAcquirePermission()) {
            LOG.info("Circuit breaker open for agent {}", host);
            return null;
        }
        long start = System.nanoTime();
        CallOutcome outcome = Retrying.run(t -> once(host, participantCredentialIds, t), props.retryWaitList(),
                props.callTimeout(), deadline, clock);
        long took = System.nanoTime() - start;
        if (outcome.breakerFailure()) {
            breaker.onError(took, TimeUnit.NANOSECONDS, new IOException("agent call failed"));
        } else {
            breaker.onSuccess(took, TimeUnit.NANOSECONDS);
        }
        return outcome.kind() == CallOutcome.Kind.OK ? outcome.count() : null;
    }

    CallOutcome once(String host, Set<String> credentialIds, Duration timeout) {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            return CallOutcome.transientFailure();
        }
        for (InetAddress a : addresses) {
            if (!policy.addressAllowed(a)) {
                LOG.info("Agent host {} resolves to a refused address", host);
                return CallOutcome.finalFailure(false);
            }
        }
        return call(host, addresses[0], credentialIds, timeout);
    }

    private CallOutcome call(String host, InetAddress address, Set<String> credentialIds, Duration timeout) {
        Timeout t = Timeout.ofMilliseconds(Math.max(1, timeout.toMillis()));
        try (PoolingHttpClientConnectionManager cm = PoolingHttpClientConnectionManagerBuilder.create()
                .setTlsSocketStrategy(ClientTlsStrategyBuilder.create().setSslContext(ssl).buildClassic())
                .setDnsResolver(pinned(host, address))
                .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(t).setSocketTimeout(t).build())
                .build();
             CloseableHttpClient client = HttpClients.custom().setConnectionManager(cm).disableAutomaticRetries()
                     .disableRedirectHandling().disableCookieManagement()
                     .setDefaultRequestConfig(RequestConfig.custom().setResponseTimeout(t).build()).build()) {
            HttpGet get = new HttpGet("https://" + host + ":" + props.agentPort() + props.agentPath());
            get.setHeader("Accept", "application/json");
            get.setHeader(Filters.CORRELATION_HEADER, Filters.correlationId());
            HttpClientContext ctx = HttpClientContext.create();
            return client.execute(get, ctx, response -> {
                byte[] body = response.getEntity() == null ? new byte[0] : EntityUtils.toByteArray(response.getEntity());
                if (!bound(ctx.getSSLSession(), credentialIds)) {
                    LOG.info("Server certificate of agent {} is not a credential of the participant", host);
                    return CallOutcome.finalFailure(false);
                }
                return response.getCode() == 200 ? parse(body) : CallOutcome.forStatus(response.getCode());
            });
        } catch (SSLException e) {
            LOG.info("TLS failure with agent {}: {}", host, e.getMessage());
            return CallOutcome.finalFailure(true);
        } catch (IOException e) {
            return CallOutcome.transientFailure();
        }
    }

    static boolean bound(SSLSession session, Set<String> credentialIds) {
        try {
            Certificate[] chain = session == null ? null : session.getPeerCertificates();
            if (chain == null || chain.length == 0 || !(chain[0] instanceof X509Certificate cert)) {
                return false;
            }
            return credentialIds.contains(CredentialIdFunction.of(cert.getPublicKey().getEncoded()));
        } catch (javax.net.ssl.SSLPeerUnverifiedException e) {
            return false;
        }
    }

    /** ActiveContractSummary: agreements and negotiations as integers of at least 0, countedAt a date-time. */
    CallOutcome parse(byte[] body) {
        try {
            JsonNode n = mapper.readTree(body);
            if (n == null || !n.isObject() || n.size() != 3) {
                return CallOutcome.finalFailure(false);
            }
            JsonNode agreements = n.get("agreements");
            JsonNode negotiations = n.get("negotiations");
            JsonNode countedAt = n.get("countedAt");
            if (!count(agreements) || !count(negotiations) || countedAt == null || !countedAt.isString()) {
                return CallOutcome.finalFailure(false);
            }
            OffsetDateTime.parse(countedAt.asString());
            return CallOutcome.ok(agreements.asInt() + negotiations.asInt());
        } catch (RuntimeException e) {
            return CallOutcome.finalFailure(false);
        }
    }

    static boolean count(JsonNode n) {
        return n != null && n.isIntegralNumber() && n.canConvertToInt() && n.asInt() >= 0;
    }

    private static DnsResolver pinned(String host, InetAddress address) {
        return new DnsResolver() {
            @Override
            public InetAddress[] resolve(String name) throws UnknownHostException {
                if (name.equalsIgnoreCase(host)) {
                    return new InetAddress[]{address};
                }
                throw new UnknownHostException(name);
            }

            @Override
            public String resolveCanonicalHostname(String name) {
                return name;
            }
        };
    }
}
