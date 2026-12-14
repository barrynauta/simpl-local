package eu.europa.ec.simpl.onboarding.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Lenient paging for the list operations: page from 0, size 1 to 100 (default 20); values that are not numbers fall
 * back to the defaults (no 5xx on malformed input). Sort entries 'field' or 'field,asc|desc' on whitelisted fields;
 * unknown fields are ignored.
 */
public final class Paging {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private Paging() {}

    public static Pageable of(String page, String size, List<String> sort, Map<String, String> fields, Sort fallback) {
        int p = parse(page, 0);
        int s = parse(size, DEFAULT_SIZE);
        if (p < 0) {
            p = 0;
        }
        if (s < 1) {
            s = DEFAULT_SIZE;
        }
        s = Math.min(s, MAX_SIZE);
        // the store's offset is an int: a page beyond that is past the end anyway and answers an empty list (D64)
        p = Math.min(p, Integer.MAX_VALUE / s - 1);
        return PageRequest.of(p, s, sort(sort, fields, fallback));
    }

    public static Sort sort(List<String> sort, Map<String, String> fields, Sort fallback) {
        List<Sort.Order> orders = new ArrayList<>();
        if (sort != null) {
            List<String> tokens = new ArrayList<>();
            for (String entry : sort) {
                if (entry != null) {
                    tokens.add(entry);
                }
            }
            for (int i = 0; i < tokens.size(); i++) {
                String[] parts = tokens.get(i).split(",");
                String field = parts[0].trim();
                Sort.Direction dir = Sort.Direction.ASC;
                if (parts.length > 1) {
                    dir = "desc".equalsIgnoreCase(parts[1].trim()) ? Sort.Direction.DESC : Sort.Direction.ASC;
                } else if (i + 1 < tokens.size() && isDirection(tokens.get(i + 1))) {
                    dir = "desc".equalsIgnoreCase(tokens.get(i + 1).trim()) ? Sort.Direction.DESC : Sort.Direction.ASC;
                    i++;
                }
                String property = fields.get(field);
                if (property != null) {
                    orders.add(new Sort.Order(dir, property));
                }
            }
        }
        return orders.isEmpty() ? fallback : Sort.by(orders);
    }

    private static boolean isDirection(String s) {
        String t = s.trim().toLowerCase(Locale.ROOT);
        return t.equals("asc") || t.equals("desc");
    }

    private static int parse(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
