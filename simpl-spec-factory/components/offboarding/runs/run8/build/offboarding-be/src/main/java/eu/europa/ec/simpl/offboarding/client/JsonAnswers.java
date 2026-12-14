package eu.europa.ec.simpl.offboarding.client;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.UUID;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Validation of neighbour answers like user input (OWA-API10). */
final class JsonAnswers {

    static final JsonMapper MAPPER = JsonMapper.builder().build();

    private JsonAnswers() {}

    static JsonNode parse(String body) {
        try {
            JsonNode node = MAPPER.readTree(body);
            if (node == null || !node.isObject()) {
                throw new NeighbourUnavailableException("The answer is not a JSON object");
            }
            return node;
        } catch (JacksonException e) {
            throw new NeighbourUnavailableException("The answer is not valid JSON", e);
        }
    }

    static boolean nonNegativeInt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isIntegralNumber() && value.canConvertToInt() && value.asInt() >= 0;
    }

    static boolean dateTime(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            return false;
        }
        try {
            OffsetDateTime.parse(value.asString());
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    static boolean uuid(JsonNode value) {
        if (value == null || !value.isString()) {
            return false;
        }
        try {
            UUID.fromString(value.asString());
            return value.asString().length() == 36;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    static boolean onlyFields(JsonNode node, Set<String> allowed) {
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) {
                return false;
            }
        }
        return true;
    }

    static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }
}
