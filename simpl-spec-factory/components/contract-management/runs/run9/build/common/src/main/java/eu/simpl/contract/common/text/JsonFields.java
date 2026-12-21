package eu.simpl.contract.common.text;

import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.FieldProblem;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * Reads and checks the fields of a JSON object body and collects every invalid field, so that a 400
 * names each of them (D27). Unknown fields are refused (D36).
 */
public final class JsonFields {

    private final JsonNode node;
    private final List<FieldProblem> problems = new ArrayList<>();

    private JsonFields(JsonNode node) {
        this.node = node;
    }

    /** @throws ApiException 400 when the body is absent or not a JSON object */
    public static JsonFields of(JsonNode body) {
        if (body == null || !body.isObject()) {
            throw ApiException.badRequest("body", "must be a JSON object");
        }
        return new JsonFields(body);
    }

    /** An empty body reads as an empty object. */
    public static JsonFields ofOptional(JsonNode body) {
        if (body == null || body.isNull() || body.isMissingNode()) {
            return new JsonFields(tools.jackson.databind.node.JsonNodeFactory.instance.objectNode());
        }
        return of(body);
    }

    public JsonFields allowOnly(Set<String> names) {
        for (String name : node.propertyNames()) {
            if (!names.contains(name)) {
                problems.add(new FieldProblem(name, "is not a known field"));
            }
        }
        return this;
    }

    public String required(String name, Pattern pattern) {
        String value = text(name, true);
        if (value != null && pattern != null && !pattern.matcher(value).matches()) {
            problems.add(new FieldProblem(name, "does not match the pattern " + pattern.pattern()));
            return null;
        }
        return value;
    }

    public String optional(String name, Pattern pattern) {
        String value = text(name, false);
        if (value != null && pattern != null && !pattern.matcher(value).matches()) {
            problems.add(new FieldProblem(name, "does not match the pattern " + pattern.pattern()));
            return null;
        }
        return value;
    }

    /** Plain text of 1 to max characters without control characters other than line breaks (D30). */
    public String text(String name, boolean required, int max) {
        String value = text(name, required);
        if (value == null) {
            return null;
        }
        if (value.isEmpty() || value.length() > max) {
            problems.add(new FieldProblem(name, "must have 1 to " + max + " characters"));
            return null;
        }
        if (PlainText.hasForbiddenControl(value)) {
            problems.add(new FieldProblem(name, "contains control characters"));
            return null;
        }
        return value;
    }

    public String text(String name, boolean required) {
        JsonNode value = node.get(name);
        if (value == null || value.isNull()) {
            if (required) {
                problems.add(new FieldProblem(name, "is required"));
            }
            return null;
        }
        if (!value.isString()) {
            problems.add(new FieldProblem(name, "must be a string"));
            return null;
        }
        if (value.stringValue().indexOf('\u0000') >= 0) {
            // PostgreSQL text cannot hold NUL; refused here instead of failing in the store
            problems.add(new FieldProblem(name, "contains a NUL character"));
            return null;
        }
        return value.stringValue();
    }

    public <E extends Enum<E>> E enumValue(String name, Class<E> type, boolean required) {
        String value = text(name, required);
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            problems.add(new FieldProblem(name, "is not an allowed value"));
            return null;
        }
    }

    public void addProblem(String field, String message) {
        problems.add(new FieldProblem(field, message));
    }

    public boolean has(String name) {
        JsonNode value = node.get(name);
        return value != null && !value.isNull();
    }

    public List<FieldProblem> problems() {
        return List.copyOf(problems);
    }

    /** @throws ApiException 400 naming every invalid field */
    public void done() {
        if (!problems.isEmpty()) {
            throw ApiException.badRequest(problems);
        }
    }
}
