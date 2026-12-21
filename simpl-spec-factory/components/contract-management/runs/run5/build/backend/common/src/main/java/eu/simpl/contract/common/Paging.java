package eu.simpl.contract.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Page and size query parameters (D21, D31, D46) and the check for unknown parameters. */
public record Paging(int page, int size) {

    public static final int MAX_SIZE = 100;

    public long offset() {
        return (long) page * size;
    }

    public static Paging from(Map<String, String[]> params, Set<String> allowed) {
        List<FieldViolation> violations = new ArrayList<>();
        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            if (!allowed.contains(entry.getKey())) {
                violations.add(new FieldViolation(entry.getKey(), "is not a known query parameter"));
            } else if (entry.getValue().length > 1) {
                violations.add(new FieldViolation(entry.getKey(), "must be given once"));
            }
        }
        int page = number(params, "page", 0, 0, 1_000_000, violations);
        int size = number(params, "size", 20, 1, MAX_SIZE, violations);
        if (!violations.isEmpty()) {
            throw ApiException.badRequest(violations);
        }
        return new Paging(page, size);
    }

    static int number(Map<String, String[]> params, String name, int fallback, int min, int max, List<FieldViolation> out) {
        String[] values = params.get(name);
        if (values == null || values.length == 0) {
            return fallback;
        }
        try {
            int value = Integer.parseInt(values[0]);
            if (value < min || value > max) {
                out.add(new FieldViolation(name, "must be between " + min + " and " + max));
            }
            return value;
        } catch (NumberFormatException e) {
            out.add(new FieldViolation(name, "must be an integer"));
            return fallback;
        }
    }

    public static String single(Map<String, String[]> params, String name) {
        String[] values = params.get(name);
        return values == null || values.length == 0 ? null : values[0];
    }
}
