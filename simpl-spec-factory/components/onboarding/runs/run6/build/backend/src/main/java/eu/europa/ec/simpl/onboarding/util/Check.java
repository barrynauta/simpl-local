package eu.europa.ec.simpl.onboarding.util;

import eu.europa.ec.simpl.onboarding.error.ApiException;
import java.util.regex.Pattern;

/** Body checks that answer 400 with a message naming the field. */
public final class Check {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Check() {}

    public static String text(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest(field + " is required");
        }
        return length(value, field, max);
    }

    public static String optionalText(String value, String field, int max) {
        return value == null ? null : length(value, field, max);
    }

    private static String length(String value, String field, int max) {
        if (value.length() > max) {
            throw ApiException.badRequest(field + " must be at most " + max + " characters");
        }
        if (value.indexOf('\u0000') >= 0) {
            throw ApiException.badRequest(field + " contains an invalid character");
        }
        return value;
    }

    public static String email(String value, String field) {
        String v = text(value, field, 255).trim();
        if (!EMAIL.matcher(v).matches()) {
            throw ApiException.badRequest(field + " must be a valid e-mail address");
        }
        return v;
    }

    public static <T> T present(T value, String field) {
        if (value == null) {
            throw ApiException.badRequest(field + " is required");
        }
        return value;
    }

    public static long timeframe(Long value, String field) {
        if (value == null) {
            throw ApiException.badRequest(field + " is required");
        }
        if (value < 0 || value > 1000) {
            throw ApiException.badRequest(field + " must be between 0 and 1000");
        }
        return value;
    }

    /** Removes NUL characters, which PostgreSQL text columns cannot hold. Used for logging-safe values only. */
    public static boolean hasNul(String s) {
        return s != null && s.indexOf('\u0000') >= 0;
    }
}
