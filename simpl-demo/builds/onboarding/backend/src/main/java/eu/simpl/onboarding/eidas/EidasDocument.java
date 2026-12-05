package eu.simpl.onboarding.eidas;

import eu.simpl.onboarding.integration.Json;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import tools.jackson.databind.JsonNode;

/**
 * The content of an eIDAS document from the Tier 1 authentication provider: a JAdES signature in flattened JSON
 * serialization whose payload holds {personType, attributes: [{uri, friendlyName, value}]}, or the same object
 * unsigned (which never verifies, D69).
 */
public record EidasDocument(boolean signed, String personType, List<Value> attributes) {

    /** One attribute with its values (an eIDAS attribute can have several). */
    public record Value(String uri, String friendlyName, List<String> values) {

        public String display() {
            return String.join(", ", values);
        }
    }

    /** Parses the document; empty when it lacks the attribute structure (D18). */
    public static Optional<EidasDocument> parse(byte[] raw) {
        JsonNode node = Json.tryParse(raw);
        if (node == null || !node.isObject()) {
            return Optional.empty();
        }
        boolean signed =
                node.path("payload").isString() && node.path("signature").isString();
        JsonNode content = node;
        if (signed) {
            try {
                content = Json.tryParse(
                        Base64.getUrlDecoder().decode(node.path("payload").stringValue()));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
            if (content == null || !content.isObject()) {
                return Optional.empty();
            }
        }
        JsonNode list = content.path("attributes");
        if (!list.isArray()) {
            return Optional.empty();
        }
        List<Value> values = new ArrayList<>();
        for (JsonNode item : list) {
            Optional<Value> value = value(item);
            if (value.isEmpty()) {
                return Optional.empty();
            }
            values.add(value.get());
        }
        return Optional.of(new EidasDocument(signed, content.path("personType").asString(null), values));
    }

    private static Optional<Value> value(JsonNode item) {
        if (!item.isObject()) {
            return Optional.empty();
        }
        String uri = item.path("uri").asString(null);
        String friendly = item.path("friendlyName").asString(null);
        if (uri == null && friendly == null) {
            return Optional.empty();
        }
        List<String> values = new ArrayList<>();
        JsonNode v = item.path("value");
        if (v.isArray()) {
            v.forEach(x -> values.add(x.asString("")));
        } else if (v.isValueNode() && !v.isNull()) {
            values.add(v.asString(""));
        }
        return Optional.of(new Value(uri, friendly, values));
    }

    /** The attribute matching the catalogue entry, by URI or friendly name. */
    public Optional<Value> find(EidasCatalogue.Attribute attribute) {
        return find(attribute.uri(), attribute.friendlyName());
    }

    public Optional<Value> find(String uri, String friendlyName) {
        return attributes.stream()
                .filter(a -> (uri != null && uri.equals(a.uri()))
                        || (a.uri() == null && friendlyName != null && friendlyName.equalsIgnoreCase(a.friendlyName())))
                .findFirst();
    }
}
