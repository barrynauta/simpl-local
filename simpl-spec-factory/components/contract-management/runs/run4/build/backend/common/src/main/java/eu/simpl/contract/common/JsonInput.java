package eu.simpl.contract.common;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Validates a JSON object body field by field and collects every violation for one 400 answer (D27, D36). */
public final class JsonInput {

    private final ObjectNode node;
    private final List<FieldViolation> violations = new ArrayList<>();

    private JsonInput(ObjectNode node) {
        this.node = node;
    }

    /** Parses a body that must be a JSON object; an absent body is an empty object when not required. */
    public static JsonInput parse(ObjectMapper mapper, byte[] body, boolean required) {
        if (body == null || body.length == 0) {
            if (required) {
                throw ApiException.badRequest("body", "is required");
            }
            return new JsonInput(mapper.createObjectNode());
        }
        return new JsonInput(parseObject(mapper, body));
    }

    public static ObjectNode parseObject(ObjectMapper mapper, byte[] body) {
        try {
            JsonNode tree = mapper.readTree(body);
            if (tree instanceof ObjectNode object) {
                return object;
            }
        } catch (JacksonException e) {
            throw ApiException.badRequest("body", "is not valid JSON");
        }
        throw ApiException.badRequest("body", "must be a JSON object");
    }

    public ObjectNode node() {
        return node;
    }

    public JsonInput allowOnly(Set<String> allowed) {
        Iterator<String> names = node.propertyNames().iterator();
        while (names.hasNext()) {
            String name = names.next();
            if (!allowed.contains(name)) {
                violations.add(new FieldViolation(name, "is not a known field"));
            }
        }
        return this;
    }

    public String string(String field, boolean required, Pattern pattern, int maxLength) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            if (required) {
                violations.add(new FieldViolation(field, "is required"));
            }
            return null;
        }
        if (!value.isString()) {
            violations.add(new FieldViolation(field, "must be a string"));
            return null;
        }
        String text = value.stringValue();
        if (text.length() > maxLength) {
            violations.add(new FieldViolation(field, "must have at most " + maxLength + " characters"));
            return null;
        }
        if (pattern != null && !pattern.matcher(text).matches()) {
            violations.add(new FieldViolation(field, "does not match " + pattern.pattern()));
            return null;
        }
        return text;
    }

    /** Plain text such as a reason or a name: 1 to maxLength characters, not blank, no control characters (D30). */
    public String text(String field, boolean required, int maxLength) {
        String text = string(field, required, null, maxLength);
        if (text == null) {
            return null;
        }
        String problem = TextRules.plainTextProblem(text);
        if (problem != null) {
            violations.add(new FieldViolation(field, problem));
            return null;
        }
        return text;
    }

    public <E extends Enum<E>> E enumValue(String field, boolean required, Class<E> type) {
        String text = string(field, required, null, 64);
        if (text == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, text);
        } catch (IllegalArgumentException e) {
            violations.add(new FieldViolation(field, "is not an allowed value"));
            return null;
        }
    }

    public Instant dateTime(String field, boolean required) {
        String text = string(field, required, null, 64);
        if (text == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(text).toInstant();
        } catch (DateTimeParseException e) {
            violations.add(new FieldViolation(field, "must be an RFC 3339 date-time"));
            return null;
        }
    }

    public void addViolation(String field, String message) {
        violations.add(new FieldViolation(field, message));
    }

    public boolean hasViolations() {
        return !violations.isEmpty();
    }

    public void done() {
        if (!violations.isEmpty()) {
            throw ApiException.badRequest(violations);
        }
    }
}
