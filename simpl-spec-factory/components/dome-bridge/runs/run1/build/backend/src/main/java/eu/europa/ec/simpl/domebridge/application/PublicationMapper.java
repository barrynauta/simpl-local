package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.InvalidParam;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Maps the description of an AI service to a TMF620 productOffering with the DOME publication schema (AD-06, D14). */
@Component
class PublicationMapper {

    private static final String VERSION = "version";

    private final JsonMapper json;

    PublicationMapper(JsonMapper json) {
        this.json = json;
    }

    /**
     * Maps the fields the schema lists; every one of them is required.
     *
     * @throws ProblemException mappingFailed, naming each field that is missing, empty or of another type
     */
    String map(DomeSchema schema, String aiServiceVersion, ObjectNode description) {
        List<InvalidParam> problems = new ArrayList<>();
        ObjectNode offering = json.createObjectNode();
        for (DomeSchema.Field field : schema.fields()) {
            JsonNode value = description.get(field.name());
            if (value == null
                    || value.isNull()
                    || value.isString() && value.stringValue().isEmpty()) {
                problems.add(new InvalidParam(field.name(), "required by the DOME publication schema"));
            } else if (!hasType(value, field.type())) {
                problems.add(new InvalidParam(field.name(), "must be of type " + field.type()));
            } else {
                offering.set(field.name(), value);
            }
        }
        if (!problems.isEmpty()) {
            throw ProblemException.mappingFailed(problems);
        }
        offering.put(VERSION, aiServiceVersion);
        return json.writeValueAsString(offering);
    }

    private static boolean hasType(JsonNode value, String type) {
        return switch (type) {
            case "string" -> value.isString();
            case "number" -> value.isNumber();
            case "integer" -> value.isIntegralNumber();
            case "boolean" -> value.isBoolean();
            case "object" -> value.isObject();
            case "array" -> value.isArray();
            default -> false;
        };
    }
}
