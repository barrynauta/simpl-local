package eu.simpl.contract.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** The inbound API keys of a service, by caller name (E3, D50). Values come from the environment. */
public class ApiKeys {

    private final Map<String, String> keysByName;

    public ApiKeys(Map<String, String> keysByName) {
        this.keysByName = new LinkedHashMap<>();
        keysByName.forEach((name, value) -> {
            if (value != null && !value.isBlank()) {
                this.keysByName.put(name, value);
            }
        });
    }

    /**
     * Finds the caller of a presented key, comparing in constant time.
     *
     * @param presented the header value
     * @return the caller name
     */
    public Optional<String> callerOf(String presented) {
        String found = null;
        for (Map.Entry<String, String> entry : keysByName.entrySet()) {
            if (Hashes.constantTimeEquals(entry.getValue(), presented)) {
                found = entry.getKey();
            }
        }
        return Optional.ofNullable(found);
    }

    public boolean contains(String value) {
        return callerOf(value).isPresent();
    }
}
