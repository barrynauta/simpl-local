package eu.simpl.onboarding.integration;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** Small helpers to read untrusted JSON answers of dependencies defensively (rule OWA-API10). */
public final class Json {

    private Json() {}

    /**
     * Reads a scalar as text.
     *
     * @param node the node, may be null
     * @return the text, or null for absent, null, object and array nodes
     */
    public static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode() || node.isObject() || node.isArray()) {
            return null;
        }
        return node.asString();
    }

    /**
     * Reads a node that holds one text or an array of texts.
     *
     * @param node the node
     * @return the texts (empty when absent)
     */
    public static List<String> texts(JsonNode node) {
        List<String> values = new ArrayList<>();
        if (node == null || node.isNull() || node.isMissingNode()) {
            return values;
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                String value = text(item);
                if (value != null) {
                    values.add(value);
                }
            }
            return values;
        }
        String value = text(node);
        if (value != null) {
            values.add(value);
        }
        return values;
    }

    /**
     * Finds the first array in an answer: the node itself, or one of the named properties of an object.
     *
     * @param node the answer
     * @param names the property names to look at
     * @return the array node, or null
     */
    public static JsonNode array(JsonNode node, String... names) {
        if (node == null) {
            return null;
        }
        if (node.isArray()) {
            return node;
        }
        if (node.isObject()) {
            for (String name : names) {
                JsonNode candidate = node.get(name);
                if (candidate != null && candidate.isArray()) {
                    return candidate;
                }
            }
        }
        return null;
    }
}
