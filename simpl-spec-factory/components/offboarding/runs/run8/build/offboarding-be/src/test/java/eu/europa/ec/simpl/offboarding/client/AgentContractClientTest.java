package eu.europa.ec.simpl.offboarding.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.domain.AddressGuard;
import eu.europa.ec.simpl.offboarding.domain.AgentAnswer;
import eu.europa.ec.simpl.offboarding.domain.CircuitBreaker;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.http.message.BasicClassicHttpResponse;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AgentContractClientTest {

    static final String HOST = "agent-01.example";
    final CloseableHttpClient http = mock(CloseableHttpClient.class);
    final Clock clock = Clock.systemUTC();
    PublicKey serverKey;
    String serverCredential;
    AgentContractClient client;
    CircuitBreaker breaker;

    @BeforeEach
    void setUp() throws Exception {
        serverKey = KeyPairGenerator.getInstance("EC").generateKeyPair().getPublic();
        serverCredential = eu.europa.ec.simpl.offboarding.domain.CredentialIdFunction.of(serverKey);
        breaker = new CircuitBreaker(2, Duration.ofSeconds(60), clock);
        client = new AgentContractClient(
                http,
                new PinnedDnsResolver(),
                new AddressGuard(List.of(".example"), List.of("10.0.0.0/8")),
                breaker,
                new RetryPolicy(Duration.ofSeconds(1), List.of(Duration.ofMillis(1), Duration.ofMillis(1)), d -> {}),
                443,
                "/contract/v1/activeContractSummary",
                d -> {});
        client.resolver(h -> new InetAddress[] {InetAddress.getByAddress(h, new byte[] {(byte) 198, 18, 0, 5})});
    }

    @SuppressWarnings("unchecked")
    void answers(int status, String body, boolean withSession) throws IOException {
        when(http.execute(any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class)))
                .thenAnswer(inv -> {
                    HttpClientContext context = inv.getArgument(1);
                    if (withSession) {
                        SSLSession session = mock(SSLSession.class);
                        Certificate cert = mock(Certificate.class);
                        when(cert.getPublicKey()).thenReturn(serverKey);
                        when(session.getPeerCertificates()).thenReturn(new Certificate[] {cert});
                        context.setSSLSession(session);
                    }
                    ClassicHttpResponse response = new BasicClassicHttpResponse(status);
                    response.setEntity(new StringEntity(body, ContentType.APPLICATION_JSON));
                    HttpClientResponseHandler<Object> handler = inv.getArgument(2);
                    return handler.handleResponse(response);
                });
    }

    Deadline deadline() {
        return Deadline.in(clock, Duration.ofSeconds(10));
    }

    @Test
    void countsAgreementsAndNegotiationsOfATrustedAgent() throws Exception {
        answers(200, "{\"agreements\":2,\"negotiations\":1,\"countedAt\":\"2026-12-01T10:00:00Z\"}", true);
        AgentAnswer answer = client.activeContracts(HOST, Set.of(serverCredential), deadline());
        assertThat(answer.possible()).isTrue();
        assertThat(answer.active()).isEqualTo(3);
    }

    @Test
    void refusesAnAgentWhoseCertificateIsNoCredentialOfTheParticipant() throws Exception {
        answers(200, "{\"agreements\":0,\"negotiations\":0,\"countedAt\":\"2026-12-01T10:00:00Z\"}", true);
        assertThat(client.activeContracts(HOST, Set.of("zOther"), deadline()).possible())
                .isFalse();
    }

    @Test
    void refusesAnAnswerThatDoesNotMatchTheSchema() throws Exception {
        answers(200, "{\"agreements\":-1,\"negotiations\":0,\"countedAt\":\"2026-12-01T10:00:00Z\"}", true);
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        answers(200, "{\"agreements\":0,\"negotiations\":0,\"countedAt\":\"x\",\"extra\":1}", true);
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        answers(200, "not json", true);
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        answers(200, "{\"agreements\":0,\"negotiations\":0,\"countedAt\":\"" + "x".repeat(70_000) + "\"}", true);
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
    }

    @Test
    void retriesTransientErrorsThenGivesUpAndOpensTheBreaker() throws Exception {
        answers(503, "", false);
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        verify(http, times(3))
                .execute(any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class));
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        assertThat(breaker.isOpen(HOST)).isTrue();
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        verify(http, times(6))
                .execute(any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class));
    }

    @Test
    void doesNotRetryARefusalOrAServerError() throws Exception {
        answers(403, "", false);
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        answers(500, "", false);
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        verify(http, times(2))
                .execute(any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void tlsFailureIsNotRetriedAndIoErrorsAre() throws Exception {
        when(http.execute(any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class)))
                .thenThrow(new SSLException("handshake"));
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        when(http.execute(any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class)))
                .thenThrow(new IOException("reset"));
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), deadline())
                        .possible())
                .isFalse();
        verify(http, times(4))
                .execute(any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class));
    }

    @Test
    void neverCallsBadHostsOrBlockedAddresses() throws Exception {
        assertThat(client.activeContracts("agent.other", Set.of(), deadline()).possible())
                .isFalse();
        assertThat(client.activeContracts("localhost", Set.of(), deadline()).possible())
                .isFalse();
        client.resolver(h -> new InetAddress[] {InetAddress.getByAddress(h, new byte[] {10, 0, 0, 1})});
        assertThat(client.activeContracts(HOST, Set.of(), deadline()).possible())
                .isFalse();
        client.resolver(h -> {
            throw new UnknownHostException(h);
        });
        assertThat(client.activeContracts(HOST, Set.of(), deadline()).possible())
                .isFalse();
        verify(http, never())
                .execute(any(ClassicHttpRequest.class), any(HttpContext.class), any(HttpClientResponseHandler.class));
    }

    @Test
    void anExpiredDeadlineEndsTheCall() throws Exception {
        answers(503, "", false);
        assertThat(client.activeContracts(HOST, Set.of(serverCredential), Deadline.in(clock, Duration.ZERO))
                        .possible())
                .isFalse();
    }

    @Test
    void pinnedResolverAnswersPinnedAddresses() throws Exception {
        PinnedDnsResolver dns = new PinnedDnsResolver();
        InetAddress[] addresses = {InetAddress.getByAddress(HOST, new byte[] {(byte) 198, 18, 0, 9})};
        dns.pin(HOST, addresses);
        assertThat(dns.resolve(HOST)).containsExactly(addresses);
        assertThat(dns.resolveCanonicalHostname(HOST)).isEqualTo(HOST);
    }
}
