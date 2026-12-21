package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.web.ApiException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.util.MultiValueMap;

/** Query parameter rules: only known names, one value each, page from 0, size 1 to 100 (D21, D31, D46). */
final class Paging {

    static final int DEFAULT_SIZE = 20;
    static final int MAX_SIZE = 100;

    private Paging() {}

    static Map<String, String> single(MultiValueMap<String, String> query, Set<String> allowed) {
        Map<String, String> values = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : query.entrySet()) {
            if (!allowed.contains(e.getKey())) {
                throw ApiException.badRequest(e.getKey(), "is not a known query parameter");
            }
            if (e.getValue().size() != 1) {
                throw ApiException.badRequest(e.getKey(), "must be given once");
            }
            values.put(e.getKey(), e.getValue().get(0));
        }
        return values;
    }

    static int page(String value) {
        return number("page", value, 0, 0, Integer.MAX_VALUE / MAX_SIZE);
    }

    static int size(String value) {
        return number("size", value, DEFAULT_SIZE, 1, MAX_SIZE);
    }

    private static int number(String name, String value, int fallback, int min, int max) {
        if (value == null) {
            return fallback;
        }
        try {
            int n = Integer.parseInt(value);
            if (n < min || n > max) {
                throw ApiException.badRequest(name, "must be between " + min + " and " + max);
            }
            return n;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(name, "must be an integer");
        }
    }
}
