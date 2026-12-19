package eu.simpl.contract.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Optional;

/** Known API keys by name; compared in constant time. */
public class ApiKeyRegistry {

    private final Map<String, String> keysByName;

    public ApiKeyRegistry(Map<String, String> keysByName) {
        this.keysByName = Map.copyOf(keysByName);
    }

    public Optional<String> nameOf(String presented) {
        if (presented == null || presented.isEmpty()) {
            return Optional.empty();
        }
        byte[] given = presented.getBytes(StandardCharsets.UTF_8);
        String found = null;
        for (Map.Entry<String, String> entry : keysByName.entrySet()) {
            if (!entry.getValue().isEmpty()
                    && MessageDigest.isEqual(given, entry.getValue().getBytes(StandardCharsets.UTF_8))) {
                found = entry.getKey();
            }
        }
        return Optional.ofNullable(found);
    }
}
