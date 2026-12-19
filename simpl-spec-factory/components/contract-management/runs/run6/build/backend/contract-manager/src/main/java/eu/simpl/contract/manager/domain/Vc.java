package eu.simpl.contract.manager.domain;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Reads fields of a stored usage contract VC; credentials are parsed as JSON only, never into code objects (D30). */
public final class Vc {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Vc() {}

    public static ObjectNode parse(String json) {
        try {
            JsonNode node = MAPPER.readTree(json);
            return node instanceof ObjectNode object ? object : null;
        } catch (JacksonException e) {
            return null;
        }
    }

    public static String subjectField(String credentialJson, String field) {
        ObjectNode vc = parse(credentialJson);
        if (vc == null) {
            return null;
        }
        ObjectNode subject = CredentialChecks.subject(vc);
        JsonNode value = subject == null ? null : subject.get(field);
        return value != null && value.isString() ? value.stringValue() : null;
    }
}
