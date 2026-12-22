package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads the reason from an error answer of DOME: short, and without control characters (D10). */
final class DomeErrors {

    private static final int MAX_LENGTH = 500;
    private static final JsonMapper JSON = JsonMapper.shared();

    private DomeErrors() {}

    /** The reason and message of a TMF620 Error, or the start of the body when it is something else. */
    static String reason(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        try {
            JsonNode error = JSON.readTree(body);
            String reason = error.path("reason").stringValue("");
            String message = error.path("message").stringValue("");
            String text = reason.isEmpty() || message.isEmpty() ? reason + message : reason + ": " + message;
            return excerpt(text.isEmpty() ? body : text);
        } catch (JacksonException _) {
            return excerpt(body);
        }
    }

    static String excerpt(String text) {
        if (text == null) {
            return "";
        }
        String clean =
                text.replaceAll("\\p{Cntrl}", "").replaceAll("\\p{Cs}", "").trim();
        return clean.codePointCount(0, clean.length()) <= MAX_LENGTH
                ? clean
                : clean.substring(0, clean.offsetByCodePoints(0, MAX_LENGTH));
    }
}
