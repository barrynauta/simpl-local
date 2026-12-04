package eu.simpl.onboarding.service;

import eu.simpl.onboarding.web.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Sort;

/** Page, size and sort query parameters (D16, D64); every malformed value answers 400 (D5 step 6). */
public record Paging(int page, int size, Sort sort) {

    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    /**
     * The page request for the store. A page whose offset does not fit the database's int offset is past the end of
     * any real table, so it is read as the last representable page: empty content, real totals (D64).
     */
    public org.springframework.data.domain.PageRequest pageRequest() {
        int safePage = (long) page * size > Integer.MAX_VALUE - size ? Integer.MAX_VALUE / size - 1 : page;
        return org.springframework.data.domain.PageRequest.of(safePage, size, sort);
    }

    public static Paging of(String page, String size, String[] sort, String defaultSort, Map<String, String> fields) {
        int p = parse(page, "page", 0, 0, Integer.MAX_VALUE);
        int s = parse(size, "size", DEFAULT_SIZE, 1, MAX_SIZE);
        return new Paging(p, s, sort(sort, defaultSort, fields));
    }

    static int parse(String value, String name, int dflt, int min, int max) {
        if (value == null) {
            return dflt;
        }
        try {
            long v = Long.parseLong(value.trim());
            if (v < min || v > max) {
                throw ApiException.invalid("Query parameter '" + name + "' must be between " + min + " and " + max);
            }
            return (int) v;
        } catch (NumberFormatException e) {
            throw ApiException.invalid("Query parameter '" + name + "' must be an integer");
        }
    }

    /** sort=field,ASC|DESC, repeatable; also accepts field alone (ASC). Ties are broken by id. */
    public static Sort sort(String[] values, String defaultSort, Map<String, String> fields) {
        List<String> items = new ArrayList<>();
        if (values == null || values.length == 0) {
            items.add(defaultSort);
        } else {
            // Spring splits "a,ASC" into two items when only one sort is given; rejoin pairs.
            for (int i = 0; i < values.length; i++) {
                String v = values[i];
                if (i + 1 < values.length && isDirection(values[i + 1]) && !v.contains(",")) {
                    items.add(v + "," + values[++i]);
                } else {
                    items.add(v);
                }
            }
        }
        List<Sort.Order> orders = new ArrayList<>();
        boolean hasId = false;
        for (String item : items) {
            String[] parts = item.split(",", -1);
            if (parts.length > 2 || parts[0].isBlank()) {
                throw ApiException.invalid("Query parameter 'sort' must be property,ASC or property,DESC");
            }
            String field = fields.get(parts[0].trim());
            if (field == null) {
                throw ApiException.invalid("Query parameter 'sort' names an unknown property");
            }
            Sort.Direction dir = Sort.Direction.ASC;
            if (parts.length == 2) {
                if (!isDirection(parts[1])) {
                    throw ApiException.invalid("Query parameter 'sort' must be property,ASC or property,DESC");
                }
                dir = Sort.Direction.valueOf(parts[1].trim().toUpperCase(Locale.ROOT));
            }
            hasId |= "id".equals(field);
            orders.add(new Sort.Order(dir, field));
        }
        if (!hasId) {
            orders.add(Sort.Order.asc("id"));
        }
        return Sort.by(orders);
    }

    private static boolean isDirection(String s) {
        String t = s.trim().toUpperCase(Locale.ROOT);
        return "ASC".equals(t) || "DESC".equals(t);
    }
}
