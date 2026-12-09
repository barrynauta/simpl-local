package eu.simpl.onboarding.service;

import java.time.Instant;
import java.util.LinkedHashMap;

/** An ordered JSON object that drops null values, so optional fields are omitted rather than sent as null. */
public class Obj extends LinkedHashMap<String, Object> {

    public Obj with(String key, Object value) {
        if (value instanceof Instant instant) {
            put(key, instant.toString());
        } else if (value instanceof Enum<?> e) {
            put(key, e.name());
        } else if (value != null) {
            put(key, value);
        }
        return this;
    }
}
