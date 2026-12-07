package eu.simpl.onboarding.web;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Strict reader of JSON request bodies against the decided schemas (D5 step 6, D31, OWT-A05): types are never
 * coerced, unknown properties and duplicate keys answer 400, and every message names the property.
 */
public final class JsonBody {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$");

    private final JsonNode node;
    private final String path;

    private JsonBody(JsonNode node, String path) {
        this.node = node;
        this.path = path;
    }

    /** Parses a request body that must be a JSON object. */
    public static JsonBody object(byte[] body) {
        JsonNode node = parse(body);
        if (!node.isObject()) {
            throw ApiException.invalid("The request body must be a JSON object");
        }
        return new JsonBody(node, "");
    }

    /** Parses a request body that must be a JSON array. */
    public static List<JsonBody> array(byte[] body, int maxItems) {
        JsonNode node = parse(body);
        if (!node.isArray()) {
            throw ApiException.invalid("The request body must be a JSON array");
        }
        return new JsonBody(node, "").items(maxItems);
    }

    private static JsonNode parse(byte[] body) {
        if (body == null || body.length == 0) {
            throw ApiException.invalid("A request body is required");
        }
        try {
            JsonNode node = MAPPER.readTree(body);
            if (node == null || node.isMissingNode() || node.isNull()) {
                throw ApiException.invalid("A request body is required");
            }
            return node;
        } catch (JacksonException e) {
            throw ApiException.invalid("The request body is not valid JSON");
        }
    }

    /** Refuses any property outside the allowed set (D31). */
    public JsonBody only(String... allowed) {
        Set<String> names = Set.of(allowed);
        List<String> unknown = new ArrayList<>();
        node.propertyNames().forEach(n -> {
            if (!names.contains(n)) {
                unknown.add(name(n));
            }
        });
        if (!unknown.isEmpty()) {
            throw ApiException.invalid("Unknown properties: " + String.join(", ", unknown));
        }
        return this;
    }

    public boolean has(String field) {
        return node.has(field);
    }

    public boolean isEmptyObject() {
        return node.isObject() && node.isEmpty();
    }

    /** True when the property is present with a non-null value. */
    public boolean present(String field) {
        return node.has(field) && !node.get(field).isNull();
    }

    public String name(String field) {
        return path.isEmpty() ? field : path + "." + field;
    }

    public Optional<String> string(String field, int min, int max) {
        if (!present(field)) {
            return Optional.empty();
        }
        JsonNode v = node.get(field);
        if (!v.isString()) {
            throw ApiException.invalid("Property " + name(field) + " must be a string");
        }
        String s = v.stringValue();
        int length = s.codePointCount(0, s.length());
        if (length < min || length > max) {
            throw ApiException.invalid(
                    "Property " + name(field) + " must have between " + min + " and " + max + " characters");
        }
        return Optional.of(s);
    }

    public String requiredString(String field, int min, int max) {
        return string(field, min, max).orElseThrow(() -> missing(field));
    }

    public Optional<String> pattern(String field, int min, int max, Pattern pattern) {
        Optional<String> s = string(field, min, max);
        s.ifPresent(v -> {
            if (!pattern.matcher(v).find()) {
                throw ApiException.invalid("Property " + name(field) + " has an invalid format");
            }
        });
        return s;
    }

    public Optional<String> email(String field, int max) {
        Optional<String> s = string(field, 1, max);
        s.ifPresent(v -> {
            if (!EMAIL.matcher(v).matches()) {
                throw ApiException.invalid("Property " + name(field) + " must be a valid e-mail address");
            }
        });
        return s;
    }

    public Optional<UUID> uuid(String field) {
        return string(field, 0, 100).map(v -> parseUuid(v, name(field)));
    }

    public UUID requiredUuid(String field) {
        return uuid(field).orElseThrow(() -> missing(field));
    }

    public Optional<Boolean> bool(String field) {
        if (!present(field)) {
            return Optional.empty();
        }
        JsonNode v = node.get(field);
        if (!v.isBoolean()) {
            throw ApiException.invalid("Property " + name(field) + " must be a boolean");
        }
        return Optional.of(v.booleanValue());
    }

    public boolean requiredBool(String field) {
        return bool(field).orElseThrow(() -> missing(field));
    }

    public Optional<Long> integer(String field, long min, long max) {
        if (!present(field)) {
            return Optional.empty();
        }
        JsonNode v = node.get(field);
        if (!v.isIntegralNumber() || !v.canConvertToLong()) {
            throw ApiException.invalid("Property " + name(field) + " must be an integer");
        }
        long value = v.longValue();
        if (value < min || value > max) {
            throw ApiException.invalid("Property " + name(field) + " must be between " + min + " and " + max);
        }
        return Optional.of(value);
    }

    public <E extends Enum<E>> Optional<E> enumValue(String field, Class<E> type) {
        return string(field, 0, 100)
                .map(v -> Arrays.stream(type.getEnumConstants())
                        .filter(c -> c.name().equals(v))
                        .findFirst()
                        .orElseThrow(() -> ApiException.invalid("Property " + name(field) + " has an invalid value")));
    }

    public <E extends Enum<E>> E requiredEnum(String field, Class<E> type) {
        return enumValue(field, type).orElseThrow(() -> missing(field));
    }

    public Optional<OffsetDateTime> dateTime(String field) {
        return string(field, 0, 64).map(v -> parseDateTime(v, name(field)));
    }

    public Optional<JsonBody> object(String field) {
        if (!present(field)) {
            return Optional.empty();
        }
        JsonNode v = node.get(field);
        if (!v.isObject()) {
            throw ApiException.invalid("Property " + name(field) + " must be an object");
        }
        return Optional.of(new JsonBody(v, name(field)));
    }

    public JsonBody requiredObject(String field) {
        return object(field).orElseThrow(() -> missing(field));
    }

    public Optional<List<JsonBody>> array(String field, int maxItems) {
        if (!present(field)) {
            return Optional.empty();
        }
        JsonNode v = node.get(field);
        if (!v.isArray()) {
            throw ApiException.invalid("Property " + name(field) + " must be an array");
        }
        return Optional.of(new JsonBody(v, name(field)).items(maxItems));
    }

    public List<JsonBody> requiredArray(String field, int maxItems) {
        return array(field, maxItems).orElseThrow(() -> missing(field));
    }

    private List<JsonBody> items(int maxItems) {
        if (node.size() > maxItems) {
            throw ApiException.invalid(
                    (path.isEmpty() ? "The list" : "Property " + path) + " must have at most " + maxItems + " items");
        }
        List<JsonBody> out = new ArrayList<>();
        int i = 0;
        for (JsonNode item : node) {
            String itemPath = (path.isEmpty() ? "" : path) + "[" + i++ + "]";
            if (!item.isObject()) {
                throw ApiException.invalid("Item " + itemPath + " must be an object");
            }
            out.add(new JsonBody(item, itemPath));
        }
        return out;
    }

    public <T> T map(Function<JsonBody, T> f) {
        return f.apply(this);
    }

    public ApiException missing(String field) {
        return ApiException.invalid("Property " + name(field) + " is required");
    }

    public static UUID parseUuid(String value, String what) {
        try {
            if (value.length() != 36) {
                throw new IllegalArgumentException("length");
            }
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw ApiException.invalid(what + " must be a UUID");
        }
    }

    public static OffsetDateTime parseDateTime(String value, String what) {
        try {
            return OffsetDateTime.parse(value);
        } catch (DateTimeParseException e) {
            throw ApiException.invalid(what + " must be an RFC 3339 date-time");
        }
    }
}
