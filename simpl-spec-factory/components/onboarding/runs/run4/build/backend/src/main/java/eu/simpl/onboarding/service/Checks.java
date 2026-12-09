package eu.simpl.onboarding.service;

import eu.simpl.onboarding.error.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** Input checks shared by the services. Every failure is a 400 with a message naming the field. */
public final class Checks {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final DateTimeFormatter SPACED = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .optionalStart().appendFraction(java.time.temporal.ChronoField.NANO_OF_SECOND, 0, 9, true).optionalEnd()
            .appendPattern("[XXX][XX][X]")
            .toFormatter(Locale.ROOT);

    private Checks() {
    }

    /** A required text of 1 to max characters after trimming; returns the trimmed value. */
    public static String text(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("The field " + field + " is required");
        }
        String v = value.trim();
        if (v.length() > max) {
            throw ApiException.badRequest("The field " + field + " must have at most " + max + " characters");
        }
        return v;
    }

    /** An optional text of at most max characters; null stays null. */
    public static String optionalText(String value, String field, int max) {
        if (value == null) {
            return null;
        }
        if (value.length() > max) {
            throw ApiException.badRequest("The field " + field + " must have at most " + max + " characters");
        }
        return value;
    }

    public static String email(String value, String field) {
        String v = text(value, field, 255);
        if (!EMAIL.matcher(v).matches()) {
            throw ApiException.badRequest("The field " + field + " must be a valid e-mail address");
        }
        return v;
    }

    public static <T> T required(T value, String field) {
        if (value == null) {
            throw ApiException.badRequest("The field " + field + " is required");
        }
        return value;
    }

    public static <E extends Enum<E>> E enumValue(Class<E> type, String value, String field) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("The field " + field + " is required");
        }
        try {
            return Enum.valueOf(type, value.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Invalid value for " + field);
        }
    }

    public static <E extends Enum<E>> E optionalEnum(Class<E> type, String value, String field) {
        return value == null ? null : enumValue(type, value, field);
    }

    public static long timeframe(Long value, String field) {
        if (value == null) {
            throw ApiException.badRequest("The field " + field + " is required");
        }
        if (value < 0 || value > 1000) {
            throw ApiException.badRequest("The field " + field + " must be between 0 and 1000");
        }
        return value;
    }

    public static UUID uuid(String value, String field) {
        try {
            return UUID.fromString(value);
        } catch (RuntimeException e) {
            throw ApiException.badRequest("Invalid value for " + field);
        }
    }

    /** Parses a date or date-time the way the contract examples write them; null when absent. */
    public static Instant instant(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.trim();
        try {
            return OffsetDateTime.parse(v).toInstant();
        } catch (DateTimeParseException ignored) {
            // next format
        }
        try {
            return Instant.parse(v);
        } catch (DateTimeParseException ignored) {
            // next format
        }
        try {
            return OffsetDateTime.parse(v, SPACED).toInstant();
        } catch (DateTimeParseException ignored) {
            // next format
        }
        try {
            return LocalDate.parse(v).atStartOfDay().toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException ignored) {
            // next format
        }
        try {
            return java.time.LocalDateTime.parse(v).toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("Invalid value for " + field);
        }
    }

    public static void pageArgs(Integer page, Integer size) {
        if (page != null && page < 0) {
            throw ApiException.badRequest("Invalid value for page");
        }
        if (size != null && size < 1) {
            throw ApiException.badRequest("Invalid value for size");
        }
    }
}
