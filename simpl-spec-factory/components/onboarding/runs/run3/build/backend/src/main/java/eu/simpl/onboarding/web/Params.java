package eu.simpl.onboarding.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Parsing of path and query parameters; anything malformed answers 400 invalidInput (D5 step 6). */
public final class Params {

    private Params() {}

    /** A page request: 0-based page, size 1 to 100 (D16), and an SQL ORDER BY clause from the sort parameters. */
    public record Page(int number, int size, String orderBy) {
        public long offset() {
            return (long) number * size;
        }
    }

    public static UUID id(String value, String name) {
        return JsonBody.parseUuid(value, "Path parameter " + name);
    }

    public static Page page(
            String page, String size, List<String> sort, Map<String, String> columns, String defaultSort) {
        int number = pageNumber(page);
        int pageSize = integer(size, "size", 10, 1, 100);
        return new Page(number, pageSize, orderBy(sort, columns, defaultSort));
    }

    /** Any page number from 0 is valid; a page past the last one answers an empty page (D64), so huge values cap. */
    static int pageNumber(String value) {
        if (value == null) {
            return 0;
        }
        try {
            java.math.BigInteger parsed = new java.math.BigInteger(value.trim());
            if (parsed.signum() < 0) {
                throw ApiException.invalid("Query parameter page must be between 0 and " + Long.MAX_VALUE);
            }
            return parsed.min(java.math.BigInteger.valueOf(Integer.MAX_VALUE / 100))
                    .intValue();
        } catch (NumberFormatException e) {
            throw ApiException.invalid("Query parameter page must be an integer");
        }
    }

    public static int integer(String value, String name, int defaultValue, int min, int max) {
        if (value == null) {
            return defaultValue;
        }
        try {
            long parsed = Long.parseLong(value.trim());
            if (parsed < min || parsed > max) {
                throw ApiException.invalid("Query parameter " + name + " must be between " + min + " and " + max);
            }
            return (int) parsed;
        } catch (NumberFormatException e) {
            throw ApiException.invalid("Query parameter " + name + " must be an integer");
        }
    }

    /**
     * Builds ORDER BY from sort values such as 'creationTimestamp,DESC'. Unknown fields or directions answer 400.
     * The id column is always added last, so pages are stable.
     */
    public static String orderBy(List<String> sort, Map<String, String> columns, String defaultSort) {
        List<String> given = sort == null
                ? List.of()
                : sort.stream().filter(v -> v != null && !v.isBlank()).toList();
        List<String> values = given.isEmpty() ? List.of(defaultSort) : given;
        List<String> clauses = new ArrayList<>();
        List<String> tokens = new ArrayList<>(values);
        for (int i = 0; i < tokens.size(); i++) {
            String[] parts = tokens.get(i).split(",", -1);
            if (parts.length > 2) {
                throw ApiException.invalid("Query parameter sort is malformed");
            }
            String column = columns.get(parts[0].trim());
            if (column == null) {
                throw ApiException.invalid("Query parameter sort names an unknown property");
            }
            String direction = parts.length == 2 ? parts[1].trim().toUpperCase(Locale.ROOT) : "ASC";
            if (!direction.equals("ASC") && !direction.equals("DESC")) {
                throw ApiException.invalid("Query parameter sort has an invalid direction");
            }
            clauses.add(column + " " + direction);
        }
        clauses.add("id ASC");
        return String.join(", ", clauses);
    }
}
