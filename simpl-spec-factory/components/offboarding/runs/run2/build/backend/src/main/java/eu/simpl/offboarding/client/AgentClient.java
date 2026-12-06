package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.CheckEvaluator.AgentAnswer;
import eu.simpl.offboarding.domain.CredentialIds;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSession;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.config.TlsConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.ClientTlsStrategyBuilder;
import org.apache.hc.client5.http.ssl.DefaultHostnameVerifier;
import org.apache.hc.client5.http.ssl.HostnameVerificationPolicy;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.SocketConfig;
import org.apache.hc.core5.util.Timeout;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;

/**
 * The contract check call to a participant agent (I10): Tier 2 mTLS with the governance authority's credential, no
 * Authorization header, host name and address checked before each call and the connection made to the checked
 * address (AD-25, OWASP-11), the server certificate bound to one of the participant's credentials (D119), retries
 * for transient errors (C7) and a circuit breaker per tier2Fqdn (C28, A34).
 */
@Component
public class AgentClient {

    private static final Pattern IPV4 = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");
    private static final Pattern HOST = Pattern.compile("^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$");

    private final OffboardingProperties props;
    private final SSLContext sslContext;
    private final CircuitBreakerRegistry breakers;
    private final List<IpAddressMatcher> blocked;
    private final Calls.Sleeper sleeper;

    @org.springframework.beans.factory.annotation.Autowired
    public AgentClient(OffboardingProperties props, SslBundles bundles) {
        this(props, bundles.getBundle("agents").createSslContext(), Calls.REAL_SLEEP);
    }

    AgentClient(OffboardingProperties props, SSLContext sslContext, Calls.Sleeper sleeper) {
        this.props = props;
        this.sslContext = sslContext;
        this.sleeper = sleeper;
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(props.breakerFailures())
                .minimumNumberOfCalls(props.breakerFailures())
                .failureRateThreshold(100f)
                .waitDurationInOpenState(props.breakerOpen())
                .permittedNumberOfCallsInHalfOpenState(1)
                .build();
        this.breakers = CircuitBreakerRegistry.of(config);
        this.blocked = java.util.stream.Stream.concat(props.blockedAddressRanges().stream(),
                        props.ownAddressRanges().stream())
                .map(String::trim).filter(s -> !s.isEmpty()).map(AgentClient::matcher).toList();
    }

    private static IpAddressMatcher matcher(String range) {
        return new IpAddressMatcher(range);
    }

    /** Asks the Contract Manager of one agent; the answer is the active count or not possible. */
    public AgentAnswer ask(String tier2Fqdn, Set<String> participantCredentialIds, Instant deadline) {
        String host = tier2Fqdn.toLowerCase(Locale.ROOT);
        if (!hostAllowed(host)) {
            return AgentAnswer.notPossible();
        }
        CircuitBreaker breaker = breakers.circuitBreaker(host);
        Calls.Outcome<Integer> outcome = Calls.withRetry(() -> oneTry(host, participantCredentialIds, breaker),
                props.retryWaits(), deadline, sleeper);
        return outcome instanceof Calls.Ok<Integer>(Integer count) ? new AgentAnswer(count) : AgentAnswer.notPossible();
    }

    /** Whether the circuit of an agent is open (for tests and metrics). */
    public boolean circuitOpen(String tier2Fqdn) {
        return breakers.circuitBreaker(tier2Fqdn.toLowerCase(Locale.ROOT)).getState() == CircuitBreaker.State.OPEN;
    }

    /** Host name check: a host name under an allowed suffix, not an IP literal, not localhost (AD-25). */
    boolean hostAllowed(String host) {
        if (host.isEmpty() || host.contains(":") || IPV4.matcher(host).matches() || "localhost".equals(host)
                || host.endsWith(".localhost") || !HOST.matcher(host).matches()) {
            return false;
        }
        for (String suffix : props.allowedAgentSuffixes()) {
            String s = suffix.trim().toLowerCase(Locale.ROOT);
            String dotted = s.startsWith(".") ? s : "." + s;
            if (!s.isEmpty() && host.endsWith(dotted) && host.length() > dotted.length()) {
                return true;
            }
        }
        return false;
    }

    /** Address check: no loopback, link-local, private or own address (AD-25). */
    boolean addressAllowed(InetAddress address) {
        if (address.isLoopbackAddress() || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isAnyLocalAddress() || address.isMulticastAddress()) {
            return false;
        }
        String text = address.getHostAddress();
        for (IpAddressMatcher m : blocked) {
            if (m.matches(text)) {
                return false;
            }
        }
        return true;
    }

    private Calls.Outcome<Integer> oneTry(String host, Set<String> credentialIds, CircuitBreaker breaker) {
        InetAddress address;
        try {
            InetAddress[] all = InetAddress.getAllByName(host);
            for (InetAddress a : all) {
                if (!addressAllowed(a)) {
                    return new Calls.Permanent<>("address refused");
                }
            }
            address = all[0];
        } catch (UnknownHostException e) {
            return recordFailure(breaker, new Calls.Transient<>("not resolved"), System.nanoTime());
        }
        if (!breaker.tryAcquirePermission()) {
            return new Calls.Permanent<>("circuit open");
        }
        long start = System.nanoTime();
        try (CloseableHttpClient client = client(address, credentialIds)) {
            String uri = "https://" + host + (props.agentPort() == 443 ? "" : ":" + props.agentPort())
                    + props.contractPath();
            HttpGet get = new HttpGet(uri);
            get.setHeader("Accept", "application/json");
            Calls.Outcome<Integer> outcome = client.execute(get, response -> {
                String body = response.getEntity() == null ? ""
                        : EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                int code = response.getCode();
                if (code != 200) {
                    return Calls.transientStatus(code) ? new Calls.Transient<>("status " + code)
                            : new Calls.Permanent<>("status " + code);
                }
                Integer total = Neighbours.BodyRules.contractSummary(body);
                return total == null ? new Calls.Permanent<>("invalid body") : new Calls.Ok<>(total);
            });
            if (outcome instanceof Calls.Ok<Integer>) {
                breaker.onSuccess(System.nanoTime() - start, TimeUnit.NANOSECONDS);
                return outcome;
            }
            return recordFailure(breaker, outcome, start);
        } catch (SSLException e) {
            return recordFailure(breaker, new Calls.Permanent<>("tls"), start);
        } catch (IOException | RuntimeException e) {
            return recordFailure(breaker, new Calls.Transient<>("connection"), start);
        }
    }

    private static Calls.Outcome<Integer> recordFailure(CircuitBreaker breaker, Calls.Outcome<Integer> outcome,
                                                        long start) {
        if (breaker.getState() != CircuitBreaker.State.OPEN) {
            breaker.onError(System.nanoTime() - start, TimeUnit.NANOSECONDS, new IOException("agent call failed"));
        }
        return outcome;
    }

    private CloseableHttpClient client(InetAddress checked, Set<String> credentialIds) {
        Timeout timeout = Timeout.of(props.callTimeout());
        HostnameVerifier verifier = new BindingVerifier(credentialIds);
        DnsResolver pinned = new DnsResolver() {
            @Override
            public InetAddress[] resolve(String host) {
                return new InetAddress[] {checked};
            }

            @Override
            public String resolveCanonicalHostname(String host) {
                return host;
            }
        };
        PoolingHttpClientConnectionManager cm = PoolingHttpClientConnectionManagerBuilder.create()
                .setDnsResolver(pinned)
                .setTlsSocketStrategy(ClientTlsStrategyBuilder.create().setSslContext(sslContext)
                        .setHostnameVerifier(verifier)
                        .setHostVerificationPolicy(HostnameVerificationPolicy.CLIENT).buildClassic())
                .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(timeout)
                        .setSocketTimeout(timeout).build())
                .setDefaultSocketConfig(SocketConfig.custom().setSoTimeout(timeout).build())
                .setDefaultTlsConfig(TlsConfig.custom().setHandshakeTimeout(timeout).build())
                .build();
        return HttpClients.custom().setConnectionManager(cm).disableAutomaticRetries().disableRedirectHandling()
                .disableCookieManagement().disableAuthCaching()
                .setDefaultRequestConfig(RequestConfig.custom().setResponseTimeout(timeout).build())
                .build();
    }

    /** Host name verification plus the binding of the server certificate to the participant (AD-25, D119). */
    static final class BindingVerifier implements HostnameVerifier {
        private final Set<String> credentialIds;
        private final DefaultHostnameVerifier standard = new DefaultHostnameVerifier();

        BindingVerifier(Set<String> credentialIds) {
            this.credentialIds = credentialIds;
        }

        @Override
        public boolean verify(String host, SSLSession session) {
            if (!standard.verify(host, session)) {
                return false;
            }
            try {
                Certificate[] chain = session.getPeerCertificates();
                return chain.length > 0 && chain[0] instanceof X509Certificate leaf
                        && credentialIds.contains(CredentialIds.of(leaf));
            } catch (SSLPeerUnverifiedException e) {
                return false;
            }
        }
    }
}
