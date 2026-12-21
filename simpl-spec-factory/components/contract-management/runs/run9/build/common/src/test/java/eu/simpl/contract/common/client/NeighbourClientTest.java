package eu.simpl.contract.common.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.RestClient;

class NeighbourClientTest {

    private static HttpServer server;
    private static String base;
    private static final List<String> SEEN = new CopyOnWriteArrayList<>();

    @BeforeAll
    static void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            SEEN.add(exchange.getRequestMethod() + " " + path + " key="
                    + exchange.getRequestHeaders().getFirst("X-Api-Key") + " corr="
                    + exchange.getRequestHeaders().getFirst("X-Correlation-Id") + " body="
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            int status =
                    switch (path) {
                        case "/missing" -> 404;
                        case "/broken" -> 500;
                        case "/empty" -> 204;
                        default -> 200;
                    };
            if (path.equals("/slow")) {
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            byte[] body = ("{\"path\":\"" + path + "\"}").getBytes(StandardCharsets.UTF_8);
            if (status == 204) {
                exchange.sendResponseHeaders(204, -1);
            } else {
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    private static NeighbourClientFactory factory() {
        return new NeighbourClientFactory(RestClient.builder(), Duration.ofSeconds(60), Duration.ofSeconds(1));
    }

    @Test
    void answersAndHeaders() {
        NeighbourClient client = factory().create("n1", base, Duration.ofSeconds(1), Map.of("X-Api-Key", "secret"));
        assertThat(client.name()).isEqualTo("n1");
        MDC.put("correlationId", "c-1");
        try {
            NeighbourResponse ok = client.call(CallKind.REQUEST, HttpMethod.POST, "/items/{id}", "{\"a\":1}", "x y");
            assertThat(ok.status()).isEqualTo(200);
            assertThat(ok.is2xx()).isTrue();
            assertThat(ok.body()).contains("/items/x y");
        } finally {
            MDC.clear();
        }
        assertThat(SEEN).anyMatch(s -> s.contains("key=secret") && s.contains("corr=c-1") && s.contains("{\"a\":1}"));
        NeighbourResponse missing = client.call(CallKind.BACKGROUND, HttpMethod.GET, "/missing", null);
        assertThat(missing.status()).isEqualTo(404);
        assertThat(missing.is2xx()).isFalse();
        assertThat(client.call(CallKind.REQUEST, HttpMethod.DELETE, "/empty", null)
                        .status())
                .isEqualTo(204);
    }

    @Test
    void failuresAreClassified() throws Exception {
        NeighbourClient client = factory().create("n2", base, Duration.ofMillis(300), Map.of());
        assertThatThrownBy(() -> client.call(CallKind.REQUEST, HttpMethod.GET, "/broken", null))
                .isInstanceOfSatisfying(NeighbourException.class, e -> {
                    assertThat(e.reason()).isEqualTo(NeighbourException.Reason.SERVER_ERROR);
                    assertThat(e.status()).isEqualTo(500);
                    assertThat(e.neighbour()).isEqualTo("n2");
                });
        assertThatThrownBy(() -> client.call(CallKind.REQUEST, HttpMethod.GET, "/slow", null))
                .isInstanceOfSatisfying(NeighbourException.class, e -> assertThat(e.reason())
                        .isEqualTo(NeighbourException.Reason.TIMEOUT));
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        NeighbourClient down =
                factory().create("n3", "http://127.0.0.1:" + closedPort, Duration.ofMillis(300), Map.of());
        assertThatThrownBy(() -> down.call(CallKind.BACKGROUND, HttpMethod.GET, "/x", null))
                .isInstanceOfSatisfying(NeighbourException.class, e -> assertThat(e.reason())
                        .isEqualTo(NeighbourException.Reason.CONNECTION));
    }

    @Test
    void breakerOpensAfterHalfOfTenCallsFailAndKindsAreSeparate() {
        NeighbourClientFactory factory = factory();
        NeighbourClient client = factory.create("n4", base, Duration.ofSeconds(1), Map.of());
        for (int i = 0; i < 5; i++) {
            client.call(CallKind.REQUEST, HttpMethod.GET, "/ok", null);
        }
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> client.call(CallKind.REQUEST, HttpMethod.GET, "/broken", null))
                    .isInstanceOf(NeighbourException.class);
        }
        assertThatThrownBy(() -> client.call(CallKind.REQUEST, HttpMethod.GET, "/ok", null))
                .isInstanceOfSatisfying(NeighbourException.class, e -> assertThat(e.reason())
                        .isEqualTo(NeighbourException.Reason.BREAKER_OPEN));
        assertThat(client.call(CallKind.BACKGROUND, HttpMethod.GET, "/ok", null).status())
                .isEqualTo(200);
        assertThat(factory.registry().circuitBreaker("n4-request").getState().name())
                .isEqualTo("OPEN");
        assertThat(client.breaker(CallKind.BACKGROUND).getName()).isEqualTo("n4-background");
    }

    @Test
    void openBreakerRecoversByItselfAfterTheOpenTime() throws Exception {
        NeighbourClientFactory factory =
                new NeighbourClientFactory(RestClient.builder(), Duration.ofMillis(300), Duration.ofSeconds(1));
        NeighbourClient client = factory.create("n5", base, Duration.ofSeconds(1), Map.of());
        for (int i = 0; i < 10; i++) {
            assertThatThrownBy(() -> client.call(CallKind.BACKGROUND, HttpMethod.GET, "/broken", null))
                    .isInstanceOf(NeighbourException.class);
        }
        assertThat(client.breaker(CallKind.BACKGROUND).getState().name()).isEqualTo("OPEN");
        long deadline = System.currentTimeMillis() + 5000;
        while (client.breaker(CallKind.BACKGROUND).getState().name().equals("OPEN")
                && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
        }
        assertThat(client.breaker(CallKind.BACKGROUND).getState().name()).isEqualTo("HALF_OPEN");
        assertThat(client.call(CallKind.BACKGROUND, HttpMethod.GET, "/ok", null).status())
                .isEqualTo(200);
        assertThat(client.breaker(CallKind.BACKGROUND).getState().name()).isEqualTo("CLOSED");
    }

    @Test
    void classifyWalksTheCauseChain() {
        assertThat(NeighbourClient.classify(new RuntimeException(new SocketTimeoutException())))
                .isEqualTo(NeighbourException.Reason.TIMEOUT);
        assertThat(NeighbourClient.classify(new RuntimeException(new HttpTimeoutException("t"))))
                .isEqualTo(NeighbourException.Reason.TIMEOUT);
        assertThat(NeighbourClient.classify(new RuntimeException("x"))).isEqualTo(NeighbourException.Reason.CONNECTION);
    }
}
