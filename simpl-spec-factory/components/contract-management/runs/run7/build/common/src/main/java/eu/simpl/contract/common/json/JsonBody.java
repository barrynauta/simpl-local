package eu.simpl.contract.common.json;

import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.FieldError;
import eu.simpl.contract.common.web.Messages;
import eu.simpl.contract.common.web.ProblemType;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Reads a JSON object body field by field and collects every invalid field (D27 'errors'). Bodies are parsed as JSON
 * only, never bound to code objects (D30). Unknown fields are refused (D36).
 */
public final class JsonBody {
    public static final Pattern ID = Pattern.compile("^[A-Za-z0-9:-]{1,128}$");
    public static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    public static final Pattern HASH = Pattern.compile("^[0-9a-f]{64}$");
    /**
     * Participant ids (providerId, consumerId, senderId): the id pattern plus '.', '_' and '%', because the decided
     * participant DIDs (E9, D44: did:web:participant.counterparty.test) contain dots. Recorded in DEVIATIONS.md.
     */
    public static final Pattern PARTICIPANT = Pattern.compile("^[A-Za-z0-9:._%-]{1,128}$");

    private final JsonNode node;
    private final List<FieldError> errors = new ArrayList<>();

    private JsonBody(JsonNode node) {
        this.node = node;
    }

    /** Parses a body that must be a JSON object; an empty body is allowed only when not required. */
    public static JsonBody parse(ObjectMapper mapper, String raw, boolean required) {
        if (raw == null || raw.isBlank()) {
            if (required) {
                throw ApiException.badRequest("body", "A JSON object body is required.");
            }
            return new JsonBody(mapper.createObjectNode());
        }
        JsonNode node;
        try {
            node = mapper.readTree(raw);
        } catch (JacksonException e) {
            throw ApiException.badRequest("body", "The request body is not valid JSON.");
        }
        if (node == null || !node.isObject()) {
            throw ApiException.badRequest("body", "The request body must be a JSON object.");
        }
        return new JsonBody(node);
    }

    public static JsonNode tree(ObjectMapper mapper, String raw) {
        return parse(mapper, raw, true).node;
    }

    public JsonNode node() {
        return node;
    }

    public JsonBody allowOnly(String... names) {
        Set<String> allowed = Set.of(names);
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) {
                errors.add(new FieldError(name, "Unknown field."));
            }
        }
        return this;
    }

    public boolean has(String name) {
        JsonNode v = node.get(name);
        return v != null && !v.isNull();
    }

    /** A string field; null when absent and optional. Adds an error when invalid. */
    public String string(String name, boolean required, Pattern pattern, int min, int max) {
        JsonNode v = node.get(name);
        if (v == null || v.isNull()) {
            if (required) {
                errors.add(new FieldError(name, "Required field is missing."));
            }
            return null;
        }
        if (!v.isString()) {
            errors.add(new FieldError(name, "Must be a string."));
            return null;
        }
        String s = v.stringValue();
        if (s.length() < min || s.length() > max) {
            errors.add(new FieldError(name, "Length must be between " + min + " and " + max + "."));
            return null;
        }
        if (pattern != null && !pattern.matcher(s).matches()) {
            errors.add(new FieldError(name, "Does not match the required pattern."));
            return null;
        }
        return s;
    }

    public String id(String name, boolean required) {
        return string(name, required, ID, 1, 128);
    }

    public String participant(String name, boolean required) {
        return string(name, required, PARTICIPANT, 1, 128);
    }

    public String uuid(String name, boolean required) {
        String s = string(name, required, UUID_PATTERN, 36, 36);
        return s == null ? null : s.toLowerCase(java.util.Locale.ROOT);
    }

    /** A plain-text value: no control characters other than line breaks (D30). */
    public String text(String name, boolean required, int min, int max) {
        String s = string(name, required, null, min, max);
        if (s != null && !TextRules.isPlainText(s)) {
            errors.add(new FieldError(name, "Contains characters that are not allowed."));
            return null;
        }
        if (s != null && s.isBlank()) {
            errors.add(new FieldError(name, "Must not be blank."));
            return null;
        }
        return s;
    }

    public <E extends Enum<E>> E enumValue(String name, boolean required, Class<E> type) {
        String s = string(name, required, null, 1, 64);
        if (s == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, s);
        } catch (IllegalArgumentException e) {
            errors.add(new FieldError(name, "Value is not allowed."));
            return null;
        }
    }

    public Instant dateTime(String name, boolean required) {
        String s = string(name, required, null, 1, 64);
        if (s == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(s).toInstant();
        } catch (DateTimeParseException e) {
            errors.add(new FieldError(name, "Must be an RFC 3339 date-time."));
            return null;
        }
    }

    public void error(String field, String message) {
        errors.add(new FieldError(field, message));
    }

    public List<FieldError> errors() {
        return List.copyOf(errors);
    }

    /** Throws the collected errors as one 400. */
    public void validate() {
        if (!errors.isEmpty()) {
            throw new ApiException(ProblemType.BAD_REQUEST, Messages.VALIDATION, errors);
        }
    }

    /** Validates a single path or query value. */
    public static String pathId(String name, String value) {
        if (value == null || !ID.matcher(value).matches()) {
            throw ApiException.badRequest(name, "Does not match the required pattern.");
        }
        return value;
    }

    public static String pathUuid(String name, String value) {
        if (value == null || !UUID_PATTERN.matcher(value).matches()) {
            throw ApiException.badRequest(name, "Must be a UUID.");
        }
        return value.toLowerCase(java.util.Locale.ROOT);
    }
}
