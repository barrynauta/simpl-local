package eu.simpl.contract.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/** Validation of a JSON object body: unknown fields, types, patterns and limits (D36, OWT-A05). */
public final class JsonBody {

    private final JsonNode node;
    private final List<FieldError> errors = new ArrayList<>();

    private JsonBody(JsonNode node) {
        this.node = node;
    }

    /**
     * Starts the validation of a body that must be a JSON object.
     *
     * @param body the parsed body, may be null
     * @return the validator
     * @throws ApiException 400 when the body is missing or not an object
     */
    public static JsonBody of(JsonNode body) {
        if (body == null || body.isMissingNode() || body.isNull()) {
            throw ApiException.badRequest("body", "A JSON object body is required");
        }
        if (!body.isObject()) {
            throw ApiException.badRequest("body", "The body must be a JSON object");
        }
        return new JsonBody(body);
    }

    public JsonNode node() {
        return node;
    }

    /**
     * Refuses every member that is not listed.
     *
     * @param names allowed members
     * @return this
     */
    public JsonBody allowOnly(String... names) {
        Set<String> allowed = new HashSet<>(Arrays.asList(names));
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) {
                errors.add(new FieldError(name, "Unknown field"));
            }
        }
        return this;
    }

    public String requiredString(String name, Pattern pattern) {
        return string(name, pattern, true);
    }

    public String optionalString(String name, Pattern pattern) {
        return string(name, pattern, false);
    }

    private String string(String name, Pattern pattern, boolean required) {
        JsonNode value = node.get(name);
        if (value == null || value.isNull()) {
            if (required) {
                errors.add(new FieldError(name, "Required"));
            }
            return null;
        }
        if (!value.isString()) {
            errors.add(new FieldError(name, "Must be a string"));
            return null;
        }
        String text = value.asString();
        if (ContentRules.hasControlCharacters(text)) {
            errors.add(new FieldError(name, "Must not contain control characters"));
            return null;
        }
        if (pattern != null && !pattern.matcher(text).matches()) {
            errors.add(new FieldError(name, "Does not match " + pattern.pattern()));
            return null;
        }
        return text;
    }

    /**
     * Reads plain text: a string of min to max characters, not blank, no control characters (D30, D31).
     *
     * @param name member name
     * @param max maximum length
     * @param required whether it must be present
     * @return the text or null
     */
    public String text(String name, int max, boolean required) {
        String text = string(name, null, required);
        if (text == null) {
            return null;
        }
        if (text.isBlank()) {
            errors.add(new FieldError(name, "Must not be blank"));
            return null;
        }
        if (text.length() > max) {
            errors.add(new FieldError(name, "Longer than " + max + " characters"));
            return null;
        }
        if (!ContentRules.isPlainText(text)) {
            errors.add(new FieldError(name, "Must be plain text without control characters other than line breaks"));
            return null;
        }
        return text;
    }

    public JsonBody error(String field, String message) {
        errors.add(new FieldError(field, message));
        return this;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    /**
     * Ends the validation.
     *
     * @throws ApiException 400 with every invalid field
     */
    public void validate() {
        if (!errors.isEmpty()) {
            throw ApiException.badRequest("Invalid request body", errors);
        }
    }
}
