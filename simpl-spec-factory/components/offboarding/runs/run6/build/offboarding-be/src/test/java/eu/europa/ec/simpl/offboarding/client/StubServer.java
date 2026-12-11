package eu.europa.ec.simpl.offboarding.client;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Small JDK HTTP stub for the client tests. Keys are "METHOD /path?query" or "METHOD /path". */
final class StubServer implements AutoCloseable {
    record Answer(int status, String body, long delayMs) {}

    record Seen(String method, String uri, Map<String, List<String>> headers, String body) {
        String header(String name) {
            for (var e : headers.entrySet()) {
                if (e.getKey().equalsIgnoreCase(name)) {
                    return e.getValue().get(0);
                }
            }
            return null;
        }
    }

    private final HttpServer server;
    private final Map<String, Deque<Answer>> answers = new ConcurrentHashMap<>();
    final List<Seen> seen = new CopyOnWriteArrayList<>();

    StubServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        server.createContext("/", ex -> {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String uri = ex.getRequestURI().toString();
            seen.add(new Seen(ex.getRequestMethod(), uri, Map.copyOf(ex.getRequestHeaders()), body));
            Answer a = next(ex.getRequestMethod() + " " + uri);
            if (a == null) {
                a = next(ex.getRequestMethod() + " " + ex.getRequestURI().getPath());
            }
            if (a == null) {
                a = new Answer(404, "", 0);
            }
            try {
                if (a.delayMs() > 0) {
                    Thread.sleep(a.delayMs());
                }
                byte[] out = a.body().getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "application/json");
                ex.sendResponseHeaders(a.status(), out.length == 0 ? -1 : out.length);
                if (out.length > 0) {
                    ex.getResponseBody().write(out);
                }
            } catch (InterruptedException | IOException e) {
                Thread.currentThread().interrupt();
            } finally {
                ex.close();
            }
        });
        server.start();
    }

    private Answer next(String key) {
        Deque<Answer> q = answers.get(key);
        if (q == null || q.isEmpty()) {
            return null;
        }
        return q.size() > 1 ? q.poll() : q.peek();
    }

    /** Adds answers for a key; the last one repeats. */
    StubServer on(String key, Answer... list) {
        answers.computeIfAbsent(key, k -> new ArrayDeque<>()).addAll(List.of(list));
        return this;
    }

    static Answer json(String body) {
        return new Answer(200, body, 0);
    }

    static Answer status(int s) {
        return new Answer(s, "", 0);
    }

    String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    List<Seen> requests(String method, String pathPrefix) {
        List<Seen> out = new ArrayList<>();
        for (Seen s : seen) {
            if (s.method().equals(method) && s.uri().startsWith(pathPrefix)) {
                out.add(s);
            }
        }
        return out;
    }

    void reset() {
        answers.clear();
        seen.clear();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
