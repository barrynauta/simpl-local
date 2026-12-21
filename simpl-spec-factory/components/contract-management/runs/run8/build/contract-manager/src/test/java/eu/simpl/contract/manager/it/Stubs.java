package eu.simpl.contract.manager.it;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** Control of the stub container. */
public final class Stubs {

    public static final List<String> PREFIXES = List.of(
            "connector",
            "vc-issuer",
            "signer",
            "wallet",
            "counterparty",
            "consent",
            "consent-ui",
            "participants",
            "contract-ui");
    private final Http http;

    public Stubs(String base) {
        this.http = new Http(base);
    }

    public void reset() {
        for (String prefix : PREFIXES) {
            mode(prefix, "OK");
            http.call("DELETE", "/" + prefix + "/__calls").send();
        }
        post("signer", "/__validationResult", Map.of("credentialId", "*", "result", "VALID"));
    }

    public void mode(String prefix, String mode) {
        http.post("/" + prefix + "/__control").json(Map.of("mode", mode)).send();
    }

    public JsonNode post(String prefix, String path, Object body) {
        return http.post("/" + prefix + path).json(body).send().json();
    }

    public List<JsonNode> calls(String prefix) {
        List<JsonNode> calls = new ArrayList<>();
        http.get("/" + prefix + "/__calls").send().json().get("calls").forEach(calls::add);
        return calls;
    }

    public List<JsonNode> calls(String prefix, String method, String path) {
        return calls(prefix).stream()
                .filter(c -> method.equals(c.get("method").asString())
                        && path.equals(c.get("path").asString()))
                .toList();
    }
}
