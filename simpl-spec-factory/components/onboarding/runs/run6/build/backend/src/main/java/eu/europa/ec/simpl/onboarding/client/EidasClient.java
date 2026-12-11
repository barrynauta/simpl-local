package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the eIDAS attributes of the logged-in user from the eIDAS userinfo service, forwarding the user's token. The
 * answer carries smssp_response, an object or a JSON string. Both a list of {friendlyName or name, value or values}
 * and a plain map of name to value(s) are read. A multi-valued attribute keeps its first value (D24).
 */
@Component
public class EidasClient {

    static final String NAME = "eIDAS service";

    private final RestClient client;
    private final String url;
    private final JsonMapper json;

    public EidasClient(RestClient.Builder builder, OnboardingProperties props, JsonMapper json) {
        var d = props.dependencies();
        this.client = Http.client(builder, null, d.connectTimeout(), d.readTimeout());
        this.url = d.eidasUserinfoUrl();
        this.json = json;
    }

    /** Attribute name (as sent) to its first value. */
    public Map<String, String> fetch(String userToken) {
        String raw = Http.call(
                NAME,
                () -> client.get()
                        .uri(url)
                        .header("Authorization", "Bearer " + userToken)
                        .retrieve()
                        .body(String.class));
        try {
            return parse(raw);
        } catch (RuntimeException e) {
            throw new DependencyException(NAME);
        }
    }

    Map<String, String> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("empty");
        }
        JsonNode root = json.readTree(raw);
        if (!root.isObject()) {
            throw new IllegalArgumentException("userinfo is not a JSON object");
        }
        JsonNode smssp = root.has("smssp_response") ? root.get("smssp_response") : root;
        if (smssp.isString()) {
            smssp = json.readTree(smssp.asString());
        }
        if (smssp.has("attributes")) {
            smssp = smssp.get("attributes");
        }
        Map<String, String> out = new LinkedHashMap<>();
        if (smssp.isArray()) {
            for (JsonNode a : smssp) {
                String name = text(a, "friendlyName", "name", "uri");
                String value = first(a.has("values") ? a.get("values") : a.get("value"));
                if (name != null && value != null) {
                    out.put(name, value);
                }
            }
        } else if (smssp.isObject()) {
            for (Map.Entry<String, JsonNode> e : smssp.properties()) {
                String value = first(e.getValue());
                if (value != null) {
                    out.put(e.getKey(), value);
                }
            }
        } else {
            throw new IllegalArgumentException("not an attribute structure");
        }
        return out;
    }

    private static String text(JsonNode node, String... names) {
        for (String n : names) {
            if (node.has(n) && node.get(n).isValueNode()) {
                return node.get(n).asString();
            }
        }
        return null;
    }

    private static String first(JsonNode v) {
        if (v == null || v.isNull()) {
            return null;
        }
        if (v.isArray()) {
            return v.isEmpty() ? null : first(v.get(0));
        }
        if (v.isObject()) {
            JsonNode inner = v.has("value") ? v.get("value") : v.get("values");
            return inner == null ? null : first(inner);
        }
        return v.asString();
    }
}
