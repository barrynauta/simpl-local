package eu.simpl.contract.common.outbound;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.contract.common.testing.StubServer;
import eu.simpl.contract.common.web.Correlation;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class OutboundTest {
    final StubServer stub = new StubServer();
    final Outbound out = new Outbound(Duration.ofSeconds(1), Duration.ofMillis(500), Duration.ofSeconds(30));

    @AfterEach
    void close() {
        stub.close();
    }

    @Test
    void passesHeadersAndAnswers2xxAnd4xx() {
        stub.on("POST", "/ok", 201, "{\"a\":1}").on("GET", "/conflict", 409, "{}");
        Correlation.set("corr-1", null);
        HttpAnswer a = out.call("n", HttpMethod.POST, stub.url() + "/ok", "{\"x\":1}", Map.of("X-Api-Key", "k"));
        Correlation.clear();
        assertThat(a.ok()).isTrue();
        assertThat(a.body()).contains("\"a\"");
        StubServer.Call c = stub.calls().get(0);
        assertThat(c.header("X-Correlation-Id")).isEqualTo("corr-1");
        assertThat(c.header("traceparent")).startsWith("00-");
        assertThat(c.header("X-Api-Key")).isEqualTo("k");
        assertThat(c.header("Content-Type")).startsWith("application/json");
        HttpAnswer conflict = out.call("n", HttpMethod.GET, stub.url() + "/conflict", null, Map.of());
        assertThat(conflict.status()).isEqualTo(409);
        assertThat(conflict.ok()).isFalse();
    }

    @Test
    void serverErrorTimeoutAndConnectionFailAndOpenTheBreaker() {
        stub.on("GET", "/fail", 503, "{}").on("GET", "/slow", c -> new StubServer.Reply(200, "{}", 1500));
        assertThatThrownBy(() -> out.call("a", HttpMethod.GET, stub.url() + "/fail", null, Map.of()))
                .isInstanceOfSatisfying(DependencyException.class, e -> {
                    assertThat(e.kind()).isEqualTo(DependencyException.Kind.SERVER_ERROR);
                    assertThat(e.status()).isEqualTo(503);
                });
        assertThatThrownBy(() -> out.call("b", HttpMethod.GET, stub.url() + "/slow", null, Map.of()))
                .isInstanceOfSatisfying(
                        DependencyException.class,
                        e -> assertThat(e.kind()).isEqualTo(DependencyException.Kind.TIMEOUT));
        assertThatThrownBy(() -> out.call("c", HttpMethod.GET, "http://127.0.0.1:1/x", null, Map.of()))
                .isInstanceOfSatisfying(
                        DependencyException.class,
                        e -> assertThat(e.kind()).isEqualTo(DependencyException.Kind.CONNECTION));
        for (int i = 0; i < 10; i++) {
            try {
                out.call("d", HttpMethod.GET, stub.url() + "/fail", null, Map.of());
            } catch (DependencyException e) {
                // counted
            }
        }
        assertThat(out.breaker("d").getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThatThrownBy(() -> out.call("d", HttpMethod.GET, stub.url() + "/fail", null, Map.of()))
                .isInstanceOfSatisfying(
                        DependencyException.class,
                        e -> assertThat(e.kind()).isEqualTo(DependencyException.Kind.CIRCUIT_OPEN));
    }

    @Test
    void clientErrorsNeverOpenTheBreaker() {
        stub.on("GET", "/c", 409, "{}");
        for (int i = 0; i < 12; i++) {
            out.call("e", HttpMethod.GET, stub.url() + "/c", null, Map.of());
        }
        assertThat(out.breaker("e").getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void kinds() {
        assertThat(Outbound.kindOf(new RuntimeException(new java.net.SocketTimeoutException())))
                .isEqualTo(DependencyException.Kind.TIMEOUT);
        assertThat(Outbound.kindOf(new RuntimeException())).isEqualTo(DependencyException.Kind.CONNECTION);
    }
}
