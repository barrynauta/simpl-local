package eu.simpl.contract.ui.it;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stand-in for the Contract Manager PATCH /contractOffers/{id}/{accept|reject}. */
public final class FakeManager {

    private static final HttpServer SERVER;
    public static volatile int status = 200;
    public static volatile long delayMillis = 0;
    public static final List<String> CALLS = new CopyOnWriteArrayList<>();
    public static final List<String> KEYS = new CopyOnWriteArrayList<>();

    static {
        try {
            SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            SERVER.createContext("/contract/v1/contractOffers/", exchange -> {
                CALLS.add(exchange.getRequestMethod() + " "
                        + exchange.getRequestURI().getPath());
                KEYS.add(String.valueOf(exchange.getRequestHeaders().getFirst("X-Api-Key")));
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                byte[] body = "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            SERVER.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
            SERVER.start();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private FakeManager() {}

    public static String url() {
        return "http://127.0.0.1:" + SERVER.getAddress().getPort() + "/contract/v1";
    }

    public static void reset() {
        status = 200;
        delayMillis = 0;
        CALLS.clear();
        KEYS.clear();
    }
}
