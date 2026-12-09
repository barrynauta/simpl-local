package eu.simpl.offboarding.ops;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.support.DomainClock;
import eu.simpl.offboarding.support.Json;
import eu.simpl.offboarding.support.Settings;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.Executors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * The management port (E106): /health/liveness, /health/readiness, /metrics (Prometheus text), and the test
 * clock /test/clock only when OFFBOARDING_TEST_CLOCK=true (E117).
 */
@Component
public class ManagementServer {
  private final Settings settings;
  private final Store store;
  private final PrometheusMeterRegistry registry;
  private final DomainClock clock;
  private HttpServer server;

  public ManagementServer(Settings settings, Store store, PrometheusMeterRegistry registry, DomainClock clock) {
    this.settings = settings;
    this.store = store;
    this.registry = registry;
    this.clock = clock;
  }

  @PostConstruct
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress(settings.managementPort), 50);
    server.setExecutor(Executors.newFixedThreadPool(4));
    server.createContext("/health/liveness", ex -> reply(ex, 200, "application/json", "{\"status\":\"UP\"}"));
    server.createContext("/health/readiness", ex -> {
      boolean up = store.ping();
      reply(ex, up ? 200 : 503, "application/json", up ? "{\"status\":\"UP\"}" : "{\"status\":\"DOWN\"}");
    });
    server.createContext("/metrics", ex -> reply(ex, 200, "text/plain; version=0.0.4; charset=utf-8",
        registry.scrape()));
    server.createContext("/test/clock", this::clock);
    server.start();
  }

  private void clock(HttpExchange ex) throws IOException {
    if (!settings.testClock) {
      reply(ex, 404, "text/plain", "not found");
      return;
    }
    switch (ex.getRequestMethod()) {
      case "PUT" -> {
        try {
          JsonNode n = Json.parse(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
          clock.set(Instant.parse(n.get("instant").asString()));
          reply(ex, 200, "application/json", "{\"instant\":\"" + clock.now() + "\"}");
        } catch (RuntimeException e) {
          reply(ex, 400, "text/plain", "body must be {\"instant\": \"<ISO 8601>\"}");
        }
      }
      case "DELETE" -> {
        clock.reset();
        reply(ex, 200, "application/json", "{\"instant\":\"" + clock.now() + "\"}");
      }
      case "GET" -> reply(ex, 200, "application/json", "{\"instant\":\"" + clock.now() + "\"}");
      default -> reply(ex, 405, "text/plain", "method not allowed");
    }
  }

  private static void reply(HttpExchange ex, int status, String type, String body) throws IOException {
    byte[] b = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", type);
    ex.sendResponseHeaders(status, b.length);
    try (OutputStream os = ex.getResponseBody()) {
      os.write(b);
    }
  }

  @PreDestroy
  void stop() {
    if (server != null) {
      server.stop(0);
    }
  }
}
