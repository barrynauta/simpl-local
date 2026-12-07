package eu.simpl.offboarding.clients;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.offboarding.TestProps;
import eu.simpl.offboarding.domain.CheckRules.Counted;
import eu.simpl.offboarding.domain.CheckRules.NotPossible;
import eu.simpl.offboarding.observability.Json;
import java.net.InetAddress;
import java.time.Duration;
import java.util.Set;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.SslBundles;

class AgentClientTest {

    @Test
    void parseSummary() {
        String at = ",\"countedAt\":\"2026-01-01T00:00:00Z\"}";
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":2,\"negotiations\":3" + at))).isEqualTo(new Counted(2, 3));
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":0,\"negotiations\":0" + at))).isEqualTo(new Counted(0, 0));
        assertThat(AgentClient.parseSummary(null)).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("[]"))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":-1,\"negotiations\":3" + at))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":1,\"negotiations\":-3" + at))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":1.5,\"negotiations\":3" + at))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":1,\"negotiations\":\"3\"" + at))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":99999999999,\"negotiations\":3" + at))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":1,\"negotiations\":99999999999" + at))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":1,\"negotiations\":3,\"countedAt\":5}"))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":1,\"negotiations\":3,\"x\":\"y\"}"))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":1,\"negotiations\":3,\"countedAt\":\"x\",\"extra\":1}"))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"agreements\":1,\"countedAt\":\"x\",\"extra\":1}"))).isNull();
        assertThat(AgentClient.parseSummary(Json.parse("{\"negotiations\":1,\"countedAt\":\"x\",\"extra\":1}"))).isNull();
    }

    @Test
    void interpret() {
        String ok = "{\"agreements\":1,\"negotiations\":0,\"countedAt\":\"t\"}";
        assertThat(AgentClient.interpret(200, ok).kind()).isEqualTo(AgentClient.Kind.COUNTED);
        assertThat(AgentClient.interpret(200, ok).counted()).isEqualTo(new Counted(1, 0));
        assertThat(AgentClient.interpret(200, "{}").kind()).isEqualTo(AgentClient.Kind.INVALID_ANSWER);
        assertThat(AgentClient.interpret(200, null).kind()).isEqualTo(AgentClient.Kind.INVALID_ANSWER);
        for (int code : new int[] {502, 503, 504}) {
            assertThat(AgentClient.interpret(code, null).kind()).isEqualTo(AgentClient.Kind.SERVER_ERROR);
            assertThat(AgentClient.interpret(code, null).cause()).startsWith("transient");
        }
        assertThat(AgentClient.interpret(500, null).kind()).isEqualTo(AgentClient.Kind.SERVER_ERROR);
        assertThat(AgentClient.interpret(500, null).cause()).isEqualTo("answer 500");
        assertThat(AgentClient.interpret(501, null).cause()).isEqualTo("answer 501");
        assertThat(AgentClient.interpret(404, null).kind()).isEqualTo(AgentClient.Kind.INVALID_ANSWER);
        assertThat(AgentClient.interpret(204, ok).kind()).isEqualTo(AgentClient.Kind.INVALID_ANSWER);
    }

    @Test
    void peerCredentialIdWithoutSession() throws Exception {
        assertThat(AgentClient.peerCredentialId(null)).isNull();
        SSLSession session = Mockito.mock(SSLSession.class);
        Mockito.when(session.getPeerCertificates()).thenThrow(new javax.net.ssl.SSLPeerUnverifiedException("x"));
        assertThat(AgentClient.peerCredentialId(session)).isNull();
        Mockito.doReturn(new java.security.cert.Certificate[0]).when(session).getPeerCertificates();
        assertThat(AgentClient.peerCredentialId(session)).isNull();
    }

    @Test
    void systemResolveLoopback() throws Exception {
        assertThat(AgentClient.systemResolve("localhost")).isNotEmpty();
        assertThat(AgentClient.systemResolve("127.0.0.1")[0]).isEqualTo(InetAddress.getByName("127.0.0.1"));
    }

    @Test
    void askRefusesBeforeAnyCall() throws Exception {
        SslBundles bundles = Mockito.mock(SslBundles.class);
        SslBundle bundle = Mockito.mock(SslBundle.class);
        Mockito.when(bundles.getBundle("agents")).thenReturn(bundle);
        Mockito.when(bundle.createSslContext()).thenReturn(SSLContext.getDefault());
        AgentClient client = new AgentClient(TestProps.of("http://localhost:1"), bundles);
        Deadline deadline = Deadline.in(Duration.ofSeconds(5));
        assertThat(client.ask("evil.org", Set.of(), deadline)).isEqualTo(new NotPossible("host name not under an allowed suffix"));
        assertThat(client.ask("localhost", Set.of(), deadline)).isInstanceOf(NotPossible.class);
        assertThat(client.ask("127.0.0.1", Set.of(), deadline)).isInstanceOf(NotPossible.class);
        // allowed suffix but unresolvable name
        AgentClient.Attempt attempt = client.once("nonexistent-host-for-test.example", Set.of(), deadline);
        assertThat(attempt.kind()).isIn(AgentClient.Kind.NO_ANSWER, AgentClient.Kind.REFUSED_BEFORE_CALL);
        assertThat(client.once("localhost", Set.of(), deadline).kind()).isEqualTo(AgentClient.Kind.REFUSED_BEFORE_CALL);
        assertThat(client.callWithRetries("localhost", Set.of(), deadline).kind()).isEqualTo(AgentClient.Kind.REFUSED_BEFORE_CALL);
        Deadline passed = Deadline.of(System.nanoTime() - 10_000_000_000L, Duration.ofSeconds(1));
        assertThat(client.callWithRetries("nonexistent-host-for-test.example", Set.of(), passed).kind()).isIn(AgentClient.Kind.NO_ANSWER);
    }
}
