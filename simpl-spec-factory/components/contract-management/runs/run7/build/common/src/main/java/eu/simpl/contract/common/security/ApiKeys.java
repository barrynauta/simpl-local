package eu.simpl.contract.common.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

/** The API keys a service accepts (E3, D50), by name. Compared in constant time. */
public class ApiKeys {
    private final Map<String, String> keys;

    public ApiKeys(Map<String, String> keys) {
        this.keys = Map.copyOf(keys);
    }

    /** The name of the key, or null when the value matches none. */
    public String nameOf(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        byte[] given = value.getBytes(StandardCharsets.UTF_8);
        String found = null;
        for (Map.Entry<String, String> e : keys.entrySet()) {
            if (e.getValue() != null
                    && !e.getValue().isEmpty()
                    && MessageDigest.isEqual(given, e.getValue().getBytes(StandardCharsets.UTF_8))) {
                found = e.getKey();
            }
        }
        return found;
    }
}
