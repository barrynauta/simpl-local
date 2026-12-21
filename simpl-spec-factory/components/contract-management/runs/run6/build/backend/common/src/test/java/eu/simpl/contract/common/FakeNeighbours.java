package eu.simpl.contract.common;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.function.Function;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** In-process fakes of the neighbours of E6 for the integration tests: modes, recorded calls and set data. */
public class FakeNeighbours implements AutoCloseable {

    /** One recorded call. */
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

    /** A planned answer. */
    public record Answer(int status, String body) {}

    public static final JsonMapper JSON = JsonMapper.builder().build();

    private final HttpServer server;
    private final List<Call> calls = new CopyOnWriteArrayList<>();
    private final Map<String, Integer> statusByPrefix = new ConcurrentHashMap<>();
    private final Map<String, Long> delayByPrefix = new ConcurrentHashMap<>();
    private final Map<String, String> credentialStatus = new ConcurrentHashMap<>();
    private final Map<String, String> consent = new ConcurrentHashMap<>();
    private final Map<String, String> emails = new ConcurrentHashMap<>();
    private final Map<String, Function<Call, Answer>> overrides = new ConcurrentHashMap<>();
    private volatile String validationResult = "VALID";
    private volatile String issuer = "did:web:issuer.provider.test";
    private volatile int validDays = 365;

    public FakeNeighbours() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newFixedThreadPool(16));
        server.start();
    }

    public String url(String prefix) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/" + prefix;
    }

    public void reset() {
        calls.clear();
        statusByPrefix.clear();
        delayByPrefix.clear();
        credentialStatus.clear();
        consent.clear();
        emails.clear();
        overrides.clear();
        validationResult = "VALID";
        issuer = "did:web:issuer.provider.test";
        validDays = 365;
    }

    /** Every call of this prefix answers this status (0 = normal). */
    public void status(String prefix, int status) {
        statusByPrefix.put(prefix, status);
    }

    public void delay(String prefix, long millis) {
        delayByPrefix.put(prefix, millis);
    }

    public void override(String prefix, Function<Call, Answer> answer) {
        overrides.put(prefix, answer);
    }

    public void credentialStatus(String id, String status) {
        credentialStatus.put(id, status);
    }

    public void validationResult(String result) {
        validationResult = result;
    }

    public void issuer(String did) {
        issuer = did;
    }

    public void validDays(int days) {
        validDays = days;
    }

    public void consent(String negotiationId, String assertionId, String status) {
        consent.put(negotiationId, "{\"consentAssertionId\":\"" + assertionId + "\",\"status\":\"" + status + "\"}");
    }

    public void email(String participantId, String email) {
        emails.put(participantId, email);
    }

    public List<Call> calls(String prefix) {
        List<Call> result = new ArrayList<>();
        for (Call c : calls) {
            if (c.path().startsWith("/" + prefix + "/")) {
                result.add(c);
            }
        }
        return result;
    }

    public List<Call> calls(String prefix, String pathSuffix) {
        return calls(prefix).stream().filter(c -> c.path().endsWith(pathSuffix)).toList();
    }

    void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Call call = new Call(ex.getRequestMethod(), path, ex.getRequestURI().getRawQuery(),
                Map.copyOf(ex.getRequestHeaders()), body);
        calls.add(call);
        String prefix = path.split("/")[1];
        Long delay = delayByPrefix.get(prefix);
        if (delay != null) {
            sleep(delay);
        }
        Answer answer = overrides.containsKey(prefix) ? overrides.get(prefix).apply(call) : null;
        if (answer == null) {
            Integer status = statusByPrefix.get(prefix);
            answer = status != null && status != 0 ? new Answer(status, "{\"error\":\"fake\"}") : normal(prefix, call);
        }
        byte[] bytes = answer.body().getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(answer.status(), bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            ex.getResponseBody().write(bytes);
        }
        ex.close();
    }

    Answer normal(String prefix, Call call) {
        return switch (prefix) {
            case "vc-issuer" -> call.path().endsWith("/status") ? status(call) : issue(call);
            case "signer" -> call.path().endsWith("/validation")
                    ? new Answer(200, "{\"result\":\"" + validationResult + "\"}")
                    : sign(call);
            case "wallet" -> new Answer(201, "{\"stored\":true}");
            case "consent" -> consentAnswer(call);
            case "participants" -> participant(call);
            case "contract-ui" -> new Answer(201, "{\"offerUrl\":\"http://frontend.test/x\"}");
            case "contract-manager" -> new Answer(200, "{\"status\":\"INITIATED\"}");
            default -> new Answer(200, "{}");
        };
    }

    public Answer issue(Call call) {
        ObjectNode request = (ObjectNode) JSON.readTree(call.body());
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        ObjectNode vc = JSON.createObjectNode();
        vc.putArray("@context").add("https://www.w3.org/ns/credentials/v2");
        vc.put("id", "urn:uuid:" + UUID.randomUUID());
        vc.putArray("type").add("VerifiableCredential");
        vc.put("issuer", issuer);
        vc.put("validFrom", now.toString());
        vc.put("validUntil", now.plus(validDays, ChronoUnit.DAYS).toString());
        vc.set("credentialSubject", request.get("credentialSubject"));
        return new Answer(201, JSON.writeValueAsString(vc));
    }

    public Answer sign(Call call) {
        ObjectNode vc = (ObjectNode) JSON.readTree(call.body());
        vc.putObject("proof").put("type", "DataIntegrityProof").put("proofValue", "zFake");
        return new Answer(200, JSON.writeValueAsString(vc));
    }

    Answer status(Call call) {
        String id = call.query() == null ? "" : java.net.URLDecoder.decode(call.query().replace("id=", ""),
                StandardCharsets.UTF_8);
        return new Answer(200, "{\"status\":\"" + credentialStatus.getOrDefault(id, "ACTIVE") + "\"}");
    }

    Answer consentAnswer(Call call) {
        for (Map.Entry<String, String> e : consent.entrySet()) {
            if (call.query() != null && call.query().contains("contractNegotiationId=" + e.getKey())) {
                return new Answer(200, "[" + e.getValue() + "]");
            }
        }
        return new Answer(200, "[]");
    }

    Answer participant(Call call) {
        String id = call.path().substring(call.path().lastIndexOf('/') + 1);
        String email = emails.get(java.net.URLDecoder.decode(id, StandardCharsets.UTF_8));
        return email == null ? new Answer(404, "{}") : new Answer(200, "{\"email\":\"" + email + "\"}");
    }

    public static JsonNode parse(String json) {
        return JSON.readTree(json);
    }

    static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
