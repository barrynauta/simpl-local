package eu.europa.ec.simpl.onboarding.util;

import eu.europa.ec.simpl.onboarding.error.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Page and sort parameters: size clamped to the maximum (D16 dropped), pages past the last are empty (D64). */
public final class Paging {

    private Paging() {}

    /**
     * Builds a page request.
     *
     * @param page zero-based page, default 0
     * @param size page size, default 10, clamped to max
     * @param sort values "property" or "property,asc|desc"
     * @param properties API property name to entity attribute
     * @param defaultSort used when no sort is given
     */
    public static PageRequest of(
            Integer page, Integer size, String[] sort, Map<String, String> properties, Sort defaultSort, int max) {
        int p = page == null ? 0 : page;
        int s = size == null ? 10 : size;
        if (p < 0) {
            throw ApiException.badRequest("page must be 0 or more");
        }
        if (s < 1) {
            throw ApiException.badRequest("size must be 1 or more");
        }
        s = Math.min(s, max);
        if ((long) p * s > Integer.MAX_VALUE) {
            throw ApiException.badRequest("page is too large");
        }
        return PageRequest.of(p, s, sort(sort, properties, defaultSort));
    }

    public static Sort sort(String[] sort, Map<String, String> properties, Sort defaultSort) {
        if (sort == null || sort.length == 0) {
            return defaultSort;
        }
        List<Sort.Order> orders = new ArrayList<>();
        List<String> tokens = new ArrayList<>();
        for (String s : sort) {
            if (s == null || s.isBlank()) {
                continue;
            }
            tokens.add(s);
        }
        for (String s : tokens) {
            String[] parts = s.split(",");
            String prop = parts[0].trim();
            String attr = properties.get(prop);
            if (attr == null) {
                throw ApiException.badRequest("Invalid sort property: " + truncate(prop));
            }
            Sort.Direction dir = Sort.Direction.ASC;
            if (parts.length > 1) {
                String d = parts[1].trim().toUpperCase(Locale.ROOT);
                if (d.equals("DESC")) {
                    dir = Sort.Direction.DESC;
                } else if (!d.equals("ASC")) {
                    throw ApiException.badRequest("Invalid sort direction: " + truncate(parts[1]));
                }
            }
            orders.add(new Sort.Order(dir, attr));
        }
        return orders.isEmpty() ? defaultSort : Sort.by(orders);
    }

    private static String truncate(String s) {
        String clean = s.replaceAll("[^A-Za-z0-9_.-]", "?");
        return clean.length() > 50 ? clean.substring(0, 50) : clean;
    }
}
