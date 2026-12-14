package eu.europa.ec.simpl.onboarding.eidas;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Reads attribute values from a stored eIDAS document (D18, D24). The exact envelope of the Tier 1 authentication
 * provider is not in the input (DEVIATIONS.md), so the parser is lenient: the attributes may sit at the root or under
 * 'smssp_response' (an object, a JSON string or base64 JSON), and may be a list of {name|definition|uri|friendlyName,
 * value|values} objects or a name-to-value map. A multi-valued attribute yields its first value (D24 as settled).
 */
@Component
public class EidasDocumentParser {

    public static final int MAX_BYTES = 1024 * 1024;

    private static final String[] NAME_KEYS = {"definition", "name", "uri", "friendlyName", "attributeName", "id"};
    private static final String[] VALUE_KEYS = {"value", "values", "attributeValue", "attributeValues"};

    private final ObjectMapper mapper;
    private final EidasCatalogue catalogue;

    public EidasDocumentParser(ObjectMapper mapper, EidasCatalogue catalogue) {
        this.mapper = mapper;
        this.catalogue = catalogue;
    }

    /** The document as a JSON object, or empty when it is not one (or above 1 MiB). */
    public Optional<JsonNode> readDocument(byte[] raw) {
        if (raw == null || raw.length == 0 || raw.length > MAX_BYTES) {
            return Optional.empty();
        }
        try {
            JsonNode node = mapper.readTree(raw);
            return node != null && node.isObject() ? Optional.of(node) : Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** Catalogue id to first value, for every attribute of the document the catalogue knows. */
    public Map<UUID, String> values(byte[] raw) {
        Map<UUID, String> out = new LinkedHashMap<>();
        readDocument(raw).ifPresent(doc -> collect(unwrap(doc), out, 0));
        return out;
    }

    private JsonNode unwrap(JsonNode doc) {
        JsonNode inner = doc.get("smssp_response");
        if (inner == null) {
            return doc;
        }
        if (inner.isString()) {
            String text = inner.asString();
            JsonNode parsed = tryParse(text);
            if (parsed == null) {
                try {
                    parsed = tryParse(new String(Base64.getDecoder().decode(text.trim()), StandardCharsets.UTF_8));
                } catch (IllegalArgumentException e) {
                    parsed = null;
                }
            }
            return parsed == null ? doc : parsed;
        }
        return inner;
    }

    private JsonNode tryParse(String text) {
        try {
            JsonNode n = mapper.readTree(text);
            return n != null && (n.isObject() || n.isArray()) ? n : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void collect(JsonNode node, Map<UUID, String> out, int depth) {
        if (node == null || depth > 6) {
            return;
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (item.isObject() && nameOf(item) != null) {
                    String name = nameOf(item);
                    catalogue.byName(name).ifPresent(a -> putFirst(out, a.id(), valueOf(item)));
                } else {
                    collect(item, out, depth + 1);
                }
            }
            return;
        }
        if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> it = node.properties().iterator();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                Optional<EidasAttribute> attr = catalogue.byName(e.getKey());
                if (attr.isPresent()) {
                    putFirst(out, attr.get().id(), scalar(e.getValue()));
                } else if (e.getValue().isContainer()) {
                    collect(e.getValue(), out, depth + 1);
                }
            }
        }
    }

    private static void putFirst(Map<UUID, String> out, UUID id, String value) {
        if (value != null && !out.containsKey(id)) {
            out.put(id, value);
        }
    }

    private static String nameOf(JsonNode item) {
        for (String k : NAME_KEYS) {
            JsonNode v = item.get(k);
            if (v != null && v.isString() && !v.asString().isBlank()) {
                return v.asString();
            }
        }
        return null;
    }

    private static String valueOf(JsonNode item) {
        for (String k : VALUE_KEYS) {
            JsonNode v = item.get(k);
            if (v != null && !v.isNull()) {
                return scalar(v);
            }
        }
        return null;
    }

    private static String scalar(JsonNode v) {
        if (v == null || v.isNull()) {
            return null;
        }
        if (v.isArray()) {
            return v.isEmpty() ? null : scalar(v.get(0));
        }
        if (v.isObject()) {
            JsonNode inner = v.get("value");
            return inner != null ? scalar(inner) : v.toString();
        }
        return v.asString();
    }
}
