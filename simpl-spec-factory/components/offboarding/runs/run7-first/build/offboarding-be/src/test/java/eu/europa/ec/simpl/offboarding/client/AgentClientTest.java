package eu.europa.ec.simpl.offboarding.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import eu.europa.ec.simpl.offboarding.domain.AddressPolicy;
import eu.europa.ec.simpl.offboarding.domain.AgentResult;
import eu.europa.ec.simpl.offboarding.domain.CredentialIdFunction;
import eu.europa.ec.simpl.offboarding.service.Deadline;
import eu.europa.ec.simpl.offboarding.support.TestPki;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.cert.Certificate;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSession;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.SystemDefaultDnsResolver;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AgentClientTest {
    static final String PATH = "/contract/v1/activeContractSummary";
    static final String OK = "{\"agreements\":1,\"negotiations\":2,\"countedAt\":\"2026-01-01T00:00:00Z\"}";
    static final AtomicReference<Object[]> ANSWER = new AtomicReference<>();
    static final AtomicInteger HITS = new AtomicInteger();
    static HttpsServer server;
    static CloseableHttpClient http;
    static Set<String> bound;
    final AddressPolicy policy = new AddressPolicy(List.of(".agents.test"), List.of());

    @BeforeAll
    static void start() throws IOException {
        TestPki pki = TestPki.get();
        server = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(pki.serverContext()));
        server.createContext(PATH, exchange -> {
            HITS.incrementAndGet();
            Object[] answer = ANSWER.get();
            byte[] body = ((String) answer[1]).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders((Integer) answer[0], body.length == 0 ? -1 : body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        DnsResolver loopback = new DnsResolver() {
            @Override
            public InetAddress[] resolve(String host) {
                return new InetAddress[] {InetAddress.getLoopbackAddress()};
            }

            @Override
            public String resolveCanonicalHostname(String host) {
                return host;
            }
        };
        http = HttpClients.custom()
                .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                        .setTlsSocketStrategy(new DefaultClientTlsStrategy(pki.clientContext()))
                        .setDnsResolver(loopback)
                        .build())
                .disableAutomaticRetries()
                .build();
        bound = Set.of(CredentialIdFunction.of(pki.server));
    }

    @AfterAll
    static void stop() throws IOException {
        server.stop(0);
        http.close();
    }

    static CircuitBreakerRegistry breakers(int failures) {
        return CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowSize(failures)
                .minimumNumberOfCalls(failures)
                .failureRateThreshold(100)
                .waitDurationInOpenState(Duration.ofMinutes(1))
                .build());
    }

    AgentClient client(CloseableHttpClient httpClient, CircuitBreakerRegistry registry) {
        return new AgentClient(
                httpClient,
                policy,
                registry,
                List.of(Duration.ofMillis(1), Duration.ofMillis(1)),
                Duration.ofSeconds(5),
                server.getAddress().getPort(),
                PATH,
                200);
    }

    AgentResult ask(AgentClient client, int status, String body, Set<String> ids) {
        ANSWER.set(new Object[] {status, body});
        HITS.set(0);
        return client.activeContracts(TestPki.SERVER_HOST.toUpperCase(), ids, Deadline.in(Duration.ofSeconds(10)));
    }

    @Test
    void countsOverMutualTls() {
        AgentClient client = client(http, breakers(5));
        AgentResult result = ask(client, 200, OK, bound);
        assertThat(result.possible()).as(String.valueOf(result.failure())).isTrue();
        assertThat(result.activeCount()).isEqualTo(3);
        assertThat(result.tier2Fqdn()).isEqualTo(TestPki.SERVER_HOST);
    }

    @Test
    void refusesAnswersItCannotUse() {
        AgentClient client = client(http, breakers(50));
        assertThat(ask(client, 200, OK, Set.of("zOther")).failure()).contains("not a credential");
        assertThat(ask(client, 404, "", bound).failure()).isEqualTo("answered 404");
        assertThat(HITS.get()).isEqualTo(1);
        assertThat(ask(client, 503, "", bound).failure()).isEqualTo("answered 503");
        assertThat(HITS.get()).isEqualTo(3);
        assertThat(ask(client, 500, "", bound).failure()).isEqualTo("answered 500");
        assertThat(ask(client, 200, "x".repeat(300), bound).failure()).isEqualTo("answer too large");
        assertThat(ask(client, 200, "{\"agreements\":1}", bound).failure()).contains("does not match");
        assertThat(ask(client, 200, "not json", bound).failure()).contains("does not match");
        assertThat(client.activeContracts("evil.example", bound, Deadline.none())
                        .failure())
                .contains("allowed suffix");
        assertThat(client.activeContracts(null, bound, Deadline.none()).possible())
                .isFalse();
        assertThat(client.activeContracts("a.agents.test", bound, Deadline.in(Duration.ZERO))
                        .failure())
                .contains("deadline");
    }

    @Test
    void breakerOpensAfterFailures() throws Exception {
        CloseableHttpClient failing = mock(CloseableHttpClient.class);
        when(failing.execute(
                        any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class)))
                .thenThrow(new IOException("reset"));
        AgentClient client = client(failing, breakers(2));
        assertThat(client.activeContracts("b.agents.test", bound, Deadline.none())
                        .failure())
                .contains("connection failure");
        assertThat(client.activeContracts("b.agents.test", bound, Deadline.none())
                        .failure())
                .contains("connection failure");
        assertThat(client.activeContracts("b.agents.test", bound, Deadline.none())
                        .failure())
                .contains("circuit breaker open");
    }

    @Test
    void mapsTransportFailures() throws Exception {
        CloseableHttpClient failing = mock(CloseableHttpClient.class);
        when(failing.execute(
                        any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class)))
                .thenThrow(new AgentClient.BlockedAddressException("blocked"))
                .thenThrow(new SSLException("handshake"))
                .thenThrow(new UnknownHostException("nx"))
                .thenThrow(new IllegalStateException("odd"));
        AgentClient client = client(failing, breakers(50));
        Deadline d = Deadline.none();
        AgentClient.Try blocked = client.once("c.agents.test", bound, d);
        assertThat(blocked.result().failure()).isEqualTo("address refused");
        assertThat(blocked.retry()).isFalse();
        AgentClient.Try tls = client.once("c.agents.test", bound, d);
        assertThat(tls.result().failure()).contains("TLS failure");
        assertThat(tls.breakerFailure()).isTrue();
        AgentClient.Try dns = client.once("c.agents.test", bound, d);
        assertThat(dns.result().failure()).isEqualTo("host name not resolved");
        assertThat(dns.retry()).isTrue();
        assertThat(client.once("c.agents.test", bound, d).result().failure()).contains("odd");
        Thread.currentThread().interrupt();
        client.sleep(Duration.ofSeconds(1));
        assertThat(Thread.interrupted()).isTrue();
    }

    @Test
    void boundChecksThePeerCertificate() throws Exception {
        assertThat(AgentClient.bound(null, bound)).isFalse();
        SSLSession unverified = mock(SSLSession.class);
        when(unverified.getPeerCertificates()).thenThrow(new SSLPeerUnverifiedException("no"));
        assertThat(AgentClient.bound(unverified, bound)).isFalse();
        SSLSession empty = mock(SSLSession.class);
        when(empty.getPeerCertificates()).thenReturn(new Certificate[0]);
        assertThat(AgentClient.bound(empty, bound)).isFalse();
        SSLSession good = mock(SSLSession.class);
        when(good.getPeerCertificates()).thenReturn(new Certificate[] {TestPki.get().server});
        assertThat(AgentClient.bound(good, bound)).isTrue();
    }

    @Test
    void guardedDnsResolver() throws Exception {
        AddressPolicy guard = new AddressPolicy(List.of(".agents.test"), List.of("203.0.113.0/24"));
        DnsResolver system = mock(DnsResolver.class);
        when(system.resolve("ok.agents.test")).thenReturn(new InetAddress[] {InetAddress.getByName("198.51.100.1")});
        when(system.resolve("own.agents.test")).thenReturn(new InetAddress[] {InetAddress.getByName("203.0.113.5")});
        when(system.resolve("lo.agents.test")).thenReturn(new InetAddress[] {InetAddress.getLoopbackAddress()});
        GuardedDnsResolver resolver = new GuardedDnsResolver(guard, system);
        assertThat(resolver.resolve("ok.agents.test")).hasSize(1);
        assertThatThrownBy(() -> resolver.resolve("own.agents.test"))
                .isInstanceOf(AgentClient.BlockedAddressException.class);
        assertThatThrownBy(() -> resolver.resolve("lo.agents.test"))
                .isInstanceOf(AgentClient.BlockedAddressException.class);
        assertThatThrownBy(() -> resolver.resolve("evil.example"))
                .isInstanceOf(AgentClient.BlockedAddressException.class);
        assertThat(resolver.resolveCanonicalHostname("x")).isEqualTo("x");
        assertThat(new GuardedDnsResolver(guard)).isNotNull();
        assertThat(SystemDefaultDnsResolver.INSTANCE).isNotNull();
    }
}
