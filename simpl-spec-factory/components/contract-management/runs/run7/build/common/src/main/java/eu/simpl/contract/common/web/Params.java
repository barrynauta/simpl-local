package eu.simpl.contract.common.web;

import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Query parameter checks (400, D31) and JSON answers with a fixed media type. */
public final class Params {
    public static final int MAX_SIZE = 100;

    private Params() {}

    /** An integer query parameter between min and max, or the default when absent. */
    public static int integer(String value, String name, int def, int min, int max) {
        if (value == null) {
            return def;
        }
        try {
            int v = Integer.parseInt(value.trim());
            if (v < min || v > max) {
                throw ApiException.badRequest(name, "Must be between " + min + " and " + max + ".");
            }
            return v;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(name, "Must be an integer.");
        }
    }

    public static <E extends Enum<E>> E enumValue(String value, String name, Class<E> type) {
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(name, "Value is not allowed.");
        }
    }

    /** A text filter of 1 to max characters. */
    public static String text(String value, String name, int max) {
        if (value == null) {
            return null;
        }
        if (value.isEmpty() || value.length() > max || !eu.simpl.contract.common.json.TextRules.isPlainText(value)) {
            throw ApiException.badRequest(name, "Must be 1 to " + max + " plain characters.");
        }
        return value;
    }

    /** Refuses a parameter given more than once. */
    public static void single(Map<String, String[]> params) {
        for (Map.Entry<String, String[]> e : params.entrySet()) {
            if (e.getValue().length > 1) {
                throw ApiException.badRequest(e.getKey(), "Must be given once.");
            }
        }
    }

    public static ResponseEntity<Object> json(int status, Object body) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    public static List<FieldError> none() {
        return List.of();
    }
}
