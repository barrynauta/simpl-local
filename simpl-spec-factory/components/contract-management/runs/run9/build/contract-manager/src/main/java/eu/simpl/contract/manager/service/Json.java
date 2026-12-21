package eu.simpl.contract.manager.service;

import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** JSON reading and writing with the application's Jackson mapper; credentials are read as trees only (D30). */
@Component
public class Json {

    private final JsonMapper mapper;

    public Json(JsonMapper mapper) {
        this.mapper = mapper;
    }

    public ObjectNode object() {
        return mapper.createObjectNode();
    }

    public String write(Object value) {
        return mapper.writeValueAsString(value);
    }

    /** @return the tree, or null when the text is absent or not JSON */
    public JsonNode read(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return mapper.readTree(text);
        } catch (JacksonException e) {
            return null;
        }
    }

    public JsonMapper mapper() {
        return mapper;
    }
}
