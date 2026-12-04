package eu.simpl.onboarding.web;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * Strict reader of a JSON request body against the decided schema (D31, D16): unknown properties answer 400,
 * read-only properties are accepted and ignored, types are never coerced. JSON parsing itself is Jackson's.
 */
public final class Body {

    /** Plain text (D25): no control characters other than newline and tab. */
    private static final Pattern PLAIN_TEXT = Pattern.compile("^[^\\x00-\\x08\\x0B-\\x1F\\x7F]*$");

    private final JsonNode node;
    private final String path;

    private Body(JsonNode node, String path) {
        this.node = node;
        this.path = path;
    }

    /** The body must be a JSON object. */
    public static Body object(JsonNode node) {
        return object(node, "");
    }

    public static Body object(JsonNode node, String path) {
        if (node == null || !node.isObject()) {
            throw ApiException.invalid(path.isEmpty() ? "The request body must be a JSON object"
                    : "Property '" + path + "' must be an object");
        }
        return new Body(node, path);
    }

    /** The body must be a JSON array of at most max items. */
    public static List<JsonNode> array(JsonNode node, int max) {
        if (node == null || !node.isArray()) {
            throw ApiException.invalid("The request body must be a JSON array");
        }
        if (node.size() > max) {
            throw ApiException.invalid("The request body has more than " + max + " items");
        }
        List<JsonNode> items = new ArrayList<>();
        node.forEach(items::add);
        return items;
    }

    public String name(String key) {
        return path.isEmpty() ? key : path + "." + key;
    }

    /** Refuses every property that is neither readable nor ignored (read-only) by the schema. */
    public Body allow(Set<String> readable, Set<String> ignored) {
        Iterator<Map.Entry<String, JsonNode>> it = node.properties().iterator();
        while (it.hasNext()) {
            String key = it.next().getKey();
            if (!readable.contains(key) && !ignored.contains(key)) {
                throw ApiException.invalid("Property '" + name(key) + "' is not accepted");
            }
        }
        return this;
    }

    public boolean has(String key) {
        JsonNode v = node.get(key);
        return v != null && !v.isNull();
    }

    /** True when the property is present, even with null. */
    public boolean present(String key) {
        return node.has(key);
    }

    public JsonNode raw(String key) {
        return node.get(key);
    }

    public String str(String key, boolean required, int min, int max) {
        JsonNode v = node.get(key);
        if (v == null || v.isNull()) {
            if (required) {
                throw ApiException.invalid("Property '" + name(key) + "' is required");
            }
            return null;
        }
        if (!v.isString()) {
            throw ApiException.invalid("Property '" + name(key) + "' must be a string");
        }
        String s = v.asString();
        if (s.indexOf('\u0000') >= 0) {
            throw ApiException.invalid("Property '" + name(key) + "' must not contain NUL characters");
        }
        if (s.length() < min || s.length() > max) {
            throw ApiException.invalid("Property '" + name(key) + "' must have " + min + " to " + max
                    + " characters");
        }
        return s;
    }

    /** A required string that is not blank after trimming; returned trimmed. */
    public String trimmed(String key, int max) {
        String s = str(key, true, 0, max);
        String t = s.strip();
        if (t.isEmpty()) {
            throw ApiException.invalid("Property '" + name(key) + "' must not be blank");
        }
        return t;
    }

    public String plainText(String key, boolean required, int min, int max) {
        String s = str(key, required, min, max);
        if (s != null && !PLAIN_TEXT.matcher(s).matches()) {
            throw ApiException.invalid("Property '" + name(key) + "' must be plain text without control characters");
        }
        return s;
    }

    public Boolean bool(String key, boolean required) {
        JsonNode v = node.get(key);
        if (v == null || v.isNull()) {
            if (required) {
                throw ApiException.invalid("Property '" + name(key) + "' is required");
            }
            return null;
        }
        if (!v.isBoolean()) {
            throw ApiException.invalid("Property '" + name(key) + "' must be a boolean");
        }
        return v.booleanValue();
    }

    public Long integer(String key, boolean required, long min, long max) {
        JsonNode v = node.get(key);
        if (v == null || v.isNull()) {
            if (required) {
                throw ApiException.invalid("Property '" + name(key) + "' is required");
            }
            return null;
        }
        if (!v.isIntegralNumber() || !v.canConvertToLong()) {
            throw ApiException.invalid("Property '" + name(key) + "' must be an integer");
        }
        long value = v.longValue();
        if (value < min || value > max) {
            throw ApiException.invalid("Property '" + name(key) + "' must be between " + min + " and " + max);
        }
        return value;
    }

    public UUID uuid(String key, boolean required) {
        String s = str(key, required, 0, 64);
        return s == null ? null : parseUuid(s, name(key));
    }

    public Instant dateTime(String key, boolean required) {
        String s = str(key, required, 0, 64);
        if (s == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(s).toInstant();
        } catch (DateTimeParseException e) {
            throw ApiException.invalid("Property '" + name(key) + "' must be an RFC 3339 date-time");
        }
    }

    public <E extends Enum<E>> E enumValue(String key, Class<E> type, boolean required) {
        String s = str(key, required, 0, 100);
        if (s == null) {
            return null;
        }
        for (E e : type.getEnumConstants()) {
            if (e.name().equals(s)) {
                return e;
            }
        }
        throw ApiException.invalid("Property '" + name(key) + "' has an unknown value");
    }

    public Body child(String key, boolean required) {
        JsonNode v = node.get(key);
        if (v == null || v.isNull()) {
            if (required) {
                throw ApiException.invalid("Property '" + name(key) + "' is required");
            }
            return null;
        }
        return object(v, name(key));
    }

    public List<JsonNode> list(String key, boolean required, int min, int max) {
        JsonNode v = node.get(key);
        if (v == null || v.isNull()) {
            if (required) {
                throw ApiException.invalid("Property '" + name(key) + "' is required");
            }
            return null;
        }
        if (!v.isArray()) {
            throw ApiException.invalid("Property '" + name(key) + "' must be an array");
        }
        if (v.size() < min || v.size() > max) {
            throw ApiException.invalid("Property '" + name(key) + "' must have " + min + " to " + max + " items");
        }
        List<JsonNode> items = new ArrayList<>();
        v.forEach(items::add);
        return items;
    }

    public static Body item(JsonNode node, String path) {
        return object(node, path);
    }

    public static UUID parseUuid(String s, String name) {
        try {
            if (s.length() != 36) {
                throw new IllegalArgumentException();
            }
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            throw ApiException.invalid("Property '" + name + "' must be a UUID");
        }
    }

    public static boolean isPlainText(String s) {
        return s == null || PLAIN_TEXT.matcher(s).matches();
    }
}
