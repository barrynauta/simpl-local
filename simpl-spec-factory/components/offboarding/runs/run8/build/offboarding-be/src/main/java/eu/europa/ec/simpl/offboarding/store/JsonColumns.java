package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import java.util.List;
import java.util.UUID;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** JSON columns of the store (jsonb). */
final class JsonColumns {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final TypeReference<List<CheckOutcome>> CHECKS = new TypeReference<>() {};
    private static final TypeReference<List<UUID>> IDS = new TypeReference<>() {};

    private JsonColumns() {}

    static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    static List<CheckOutcome> checks(String json) {
        return json == null ? List.of() : MAPPER.readValue(json, CHECKS);
    }

    static List<UUID> ids(String json) {
        return json == null ? List.of() : MAPPER.readValue(json, IDS);
    }
}
