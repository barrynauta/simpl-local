package eu.simpl.contract.common.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** The inbound API keys of a service (E3, D50), compared in constant time. */
public class ApiKeyRegistry {

    private final Map<String, byte[]> keysByName = new LinkedHashMap<>();

    /**
     * @param keysByName key name to key value; blank values are ignored
     * @throws IllegalArgumentException when two names share one value
     */
    public ApiKeyRegistry(Map<String, String> keysByName) {
        keysByName.forEach((name, value) -> {
            if (value != null && !value.isBlank()) {
                byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
                boolean duplicate =
                        this.keysByName.values().stream().anyMatch(existing -> MessageDigest.isEqual(existing, bytes));
                if (duplicate) {
                    throw new IllegalArgumentException("Two inbound API keys have the same value");
                }
                this.keysByName.put(name, bytes);
            }
        });
    }

    public Optional<String> nameOf(String presented) {
        if (presented == null || presented.isEmpty()) {
            return Optional.empty();
        }
        byte[] candidate = presented.getBytes(StandardCharsets.UTF_8);
        String found = null;
        for (Map.Entry<String, byte[]> entry : keysByName.entrySet()) {
            if (MessageDigest.isEqual(entry.getValue(), candidate)) {
                found = entry.getKey();
            }
        }
        return Optional.ofNullable(found);
    }

    /** True when the value equals one of the inbound keys (used by D65). */
    public boolean contains(String value) {
        return nameOf(value).isPresent();
    }
}
