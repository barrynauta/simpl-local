package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.Types.CheckOutcome;
import eu.simpl.offboarding.domain.Types.CheckType;
import eu.simpl.offboarding.domain.Types.ForcedSummary;
import eu.simpl.offboarding.domain.Types.Outcome;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** JSON helpers shared by the store, the clients and the web layer. */
public final class Json {

    public static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    public static String write(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    public static JsonNode read(String text) {
        return MAPPER.readTree(text);
    }

    public static List<Map<String, Object>> checksToMaps(List<CheckOutcome> checks) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (CheckOutcome c : checks) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("check", c.check().name());
            m.put("outcome", c.outcome().name());
            if (c.activeCount() != null) {
                m.put("activeCount", c.activeCount());
            }
            list.add(m);
        }
        return list;
    }

    public static List<CheckOutcome> checksFrom(String json) {
        List<CheckOutcome> list = new ArrayList<>();
        for (JsonNode n : read(json)) {
            JsonNode count = n.get("activeCount");
            list.add(new CheckOutcome(CheckType.valueOf(n.get("check").asString()),
                    Outcome.valueOf(n.get("outcome").asString()),
                    count == null || count.isNull() ? null : count.asInt()));
        }
        return list;
    }

    public static Map<String, Object> forcedToMap(ForcedSummary f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.id().toString());
        m.put("requestedBy", f.requestedBy());
        m.put("confirmedBy", f.confirmedBy());
        m.put("reason", f.reason());
        return m;
    }

    public static ForcedSummary forcedFrom(String json) {
        if (json == null) {
            return null;
        }
        JsonNode n = read(json);
        return new ForcedSummary(UUID.fromString(n.get("id").asString()), n.get("requestedBy").asString(),
                n.get("confirmedBy").asString(), n.get("reason").asString());
    }

    public static List<UUID> uuidsFrom(String json) {
        List<UUID> list = new ArrayList<>();
        for (JsonNode n : read(json)) {
            list.add(UUID.fromString(n.asString()));
        }
        return list;
    }
}
