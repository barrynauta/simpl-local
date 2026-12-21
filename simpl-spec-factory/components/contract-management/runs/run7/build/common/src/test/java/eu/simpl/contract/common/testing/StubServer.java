package eu.simpl.contract.common.testing;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.function.Function;

/** A small in-process HTTP stub for tests: answers registered method and path patterns, records every call. */
public class StubServer implements AutoCloseable {
    /** A recorded request. */
    public record Call(String method, String path, String query, Map<String, List<String>> headers, String body) {
        public String header(String name) {
            for (Map.Entry<String, List<String>> e : headers.entrySet()) {
                if (e.getKey().equalsIgnoreCase(name)) {
                    return e.getValue().get(0);
                }
            }
            return null;
        }
    }

    /** An answer. */
    public record Reply(int status, String body, long delayMillis) {
        public static Reply json(int status, String body) {
            return new Reply(status, body, 0);
        }
    }

    private final HttpServer server;
    private final Map<String, Function<Call, Reply>> routes = new java.util.LinkedHashMap<>();
    private final List<Call> calls = new CopyOnWriteArrayList<>();

    public StubServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.setExecutor(Executors.newFixedThreadPool(16));
        server.createContext("/", this::handle);
        server.start();
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Registers an answer for a method and a path regex. */
    public StubServer on(String method, String pathRegex, Function<Call, Reply> reply) {
        synchronized (routes) {
            routes.remove(method + " " + pathRegex);
            routes.put(method + " " + pathRegex, reply);
        }
        return this;
    }

    public StubServer on(String method, String pathRegex, int status, String body) {
        return on(method, pathRegex, c -> Reply.json(status, body));
    }

    public List<Call> calls() {
        return List.copyOf(calls);
    }

    public List<Call> calls(String pathRegex) {
        return calls.stream().filter(c -> c.path().matches(pathRegex)).toList();
    }

    public void reset() {
        calls.clear();
        synchronized (routes) {
            routes.clear();
        }
    }

    private void handle(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Call call = new Call(
                ex.getRequestMethod(),
                ex.getRequestURI().getPath(),
                ex.getRequestURI().getRawQuery(),
                Map.copyOf(ex.getRequestHeaders()),
                body);
        calls.add(call);
        Reply reply = Reply.json(404, "{}");
        List<Map.Entry<String, Function<Call, Reply>>> newestFirst;
        synchronized (routes) {
            newestFirst = new java.util.ArrayList<>(routes.entrySet());
        }
        java.util.Collections.reverse(newestFirst);
        for (Map.Entry<String, Function<Call, Reply>> r : newestFirst) {
            String[] key = r.getKey().split(" ", 2);
            if (key[0].equals(call.method()) && call.path().matches(key[1])) {
                reply = r.getValue().apply(call);
                break;
            }
        }
        if (reply.delayMillis() > 0) {
            try {
                Thread.sleep(reply.delayMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        byte[] bytes = reply.body() == null ? new byte[0] : reply.body().getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        try {
            ex.sendResponseHeaders(reply.status(), bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                try (OutputStream out = ex.getResponseBody()) {
                    out.write(bytes);
                }
            }
        } catch (IOException e) {
            // client went away (timeout tests)
        }
        ex.close();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
