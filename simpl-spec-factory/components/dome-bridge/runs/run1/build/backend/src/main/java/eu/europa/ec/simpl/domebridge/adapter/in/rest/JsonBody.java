package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import eu.europa.ec.simpl.domebridge.domain.InvalidParam;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * A JSON request body, read field by field against the limits of the contract. It collects every wrong field; {@link
 * #requireValid()} refuses the request with all of them. Unknown properties are ignored (D38).
 */
final class JsonBody {

    private static final JsonMapper JSON = JsonMapper.shared();
    private static final String REQUIRED = "is required";

    private final ObjectNode root;
    private final List<InvalidParam> invalid = new ArrayList<>();

    private JsonBody(ObjectNode root) {
        this.root = root;
    }

    /**
     * Parses the body. Without a body, the answer names the body and every missing field.
     *
     * @throws ProblemException badRequest when it is not a JSON object
     */
    static JsonBody of(HttpServletRequest request) {
        byte[] bytes = RequestFacts.body(request);
        if (bytes.length == 0) {
            JsonBody missing = new JsonBody(JSON.createObjectNode());
            missing.reject("body", REQUIRED);
            return missing;
        }
        try {
            if (JSON.readTree(bytes) instanceof ObjectNode object) {
                return new JsonBody(object);
            }
        } catch (JacksonException _) {
            throw ProblemException.badRequest("body", "is not valid JSON");
        }
        throw ProblemException.badRequest("body", "must be a JSON object");
    }

    /**
     * Ends the validation.
     *
     * @throws ProblemException badRequest naming every wrong field
     */
    void requireValid() {
        if (!invalid.isEmpty()) {
            throw ProblemException.badRequest(invalid);
        }
    }

    boolean has(String name) {
        return root.has(name);
    }

    void reject(String name, String reason) {
        invalid.add(new InvalidParam(name, reason));
    }

    /** A required string; null when it is wrong, and then it is recorded. */
    String requiredText(String name, int maxLength) {
        if (!root.has(name)) {
            reject(name, REQUIRED);
            return null;
        }
        return optionalText(name, maxLength);
    }

    /** An optional string; an explicit null is not allowed. */
    String optionalText(String name, int maxLength) {
        return root.has(name) ? text(name, root.get(name), maxLength) : null;
    }

    /** An optional string that must also satisfy a rule. */
    String checkedText(String name, String value, Predicate<String> rule, String reason) {
        if (value != null && !rule.test(value)) {
            reject(name, reason);
            return null;
        }
        return value;
    }

    /** True when the property is present with the value null. */
    boolean isNull(String name) {
        return root.has(name) && root.get(name).isNull();
    }

    /** A required value of an enumeration. */
    <E extends Enum<E>> E requiredEnum(String name, Class<E> type) {
        JsonNode value = root.get(name);
        if (value == null) {
            reject(name, REQUIRED);
            return null;
        }
        E[] constants = type.getEnumConstants();
        return Arrays.stream(constants)
                .filter(constant -> value.isString() && constant.name().equals(value.stringValue()))
                .findFirst()
                .orElseGet(() -> {
                    reject(name, "must be one of " + Arrays.toString(constants));
                    return null;
                });
    }

    /** An optional whole number within limits. */
    int integer(String name, int defaultValue, int min, int max) {
        if (!root.has(name)) {
            return defaultValue;
        }
        JsonNode node = root.get(name);
        BigInteger value = node.isNumber() ? whole(node) : null;
        if (value == null) {
            reject(name, "must be a whole number");
        } else if (value.compareTo(BigInteger.valueOf(min)) < 0 || value.compareTo(BigInteger.valueOf(max)) > 0) {
            reject(name, "must be from " + min + " to " + max);
        } else {
            return value.intValue();
        }
        return defaultValue;
    }

    /** An optional list of strings; null when absent. */
    List<String> textList(String name, int maxItems, int maxLength) {
        if (!root.has(name)) {
            return null;
        }
        JsonNode node = root.get(name);
        if (!node.isArray() || node.size() > maxItems) {
            reject(name, "must be a list of at most " + maxItems + " items");
            return null;
        }
        List<String> items = new ArrayList<>();
        for (int i = 0; i < node.size(); i++) {
            items.add(text(name + "[" + i + "]", node.get(i), maxLength));
        }
        return items;
    }

    /** An optional object with string values; empty when absent. */
    Map<String, String> textMap(String name, int maxEntries, int maxLength) {
        if (!root.has(name)) {
            return Map.of();
        }
        JsonNode node = root.get(name);
        if (!node.isObject() || node.size() > maxEntries) {
            reject(name, "must be an object with at most " + maxEntries + " properties");
            return Map.of();
        }
        Map<String, String> entries = new LinkedHashMap<>();
        node.properties()
                .forEach(entry ->
                        entries.put(entry.getKey(), text(name + "." + entry.getKey(), entry.getValue(), maxLength)));
        return entries;
    }

    /** A required object that must also satisfy a rule; the rule gives the reason of a refusal, or null. */
    ObjectNode requiredObject(String name, Function<ObjectNode, String> rule) {
        if (!root.has(name)) {
            reject(name, REQUIRED);
            return null;
        }
        if (!(root.get(name) instanceof ObjectNode object)) {
            reject(name, "must be an object");
            return null;
        }
        String reason = rule.apply(object);
        if (reason != null) {
            reject(name, reason);
        }
        return object;
    }

    private String text(String name, JsonNode node, int maxLength) {
        if (!node.isString()) {
            reject(name, "must be a string");
            return null;
        }
        String value = node.stringValue();
        if (value.codePointCount(0, value.length()) > maxLength) {
            reject(name, "must be at most " + maxLength + " characters");
            return null;
        }
        return checkedText(name, value, TextRules::isStorable, TextRules.NOT_STORABLE);
    }

    /** The value of a whole number, 1.0 included; null when it has a fraction or is out of any useful range. */
    private static BigInteger whole(JsonNode node) {
        if (node.isIntegralNumber()) {
            return node.bigIntegerValue();
        }
        if (!Double.isFinite(node.doubleValue(Double.NaN))) {
            return null;
        }
        BigDecimal value = node.decimalValue();
        boolean small = value.precision() - (long) value.scale() <= Integer.SIZE;
        return small && value.stripTrailingZeros().scale() <= 0 ? value.toBigInteger() : null;
    }
}
