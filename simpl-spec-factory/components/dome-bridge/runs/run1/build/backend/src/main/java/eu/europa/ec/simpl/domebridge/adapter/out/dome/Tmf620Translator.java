package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.domebridge.config.DomeProperties.Environment;
import eu.europa.ec.simpl.domebridge.domain.DomeOffering;
import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Translates TMF620 productOffering objects into DOME offerings in the language of the Bridge (AD-02). */
@Component
class Tmf620Translator {

    private static final Logger LOG = LoggerFactory.getLogger(Tmf620Translator.class);
    private static final Set<String> REFERENCES = Set.of("category", "productSpecification");
    private static final String NAME = "name";

    private final JsonMapper json;

    Tmf620Translator(JsonMapper json) {
        this.json = json;
    }

    /** The query parameter for a field of the DOME search schema; a reference is matched on its name (D6). */
    static String filterParameter(String field) {
        return REFERENCES.contains(field) ? field + "." + NAME : field;
    }

    /** When DOME last changed the offering; unknown sorts first. */
    static Instant lastUpdate(JsonNode item) {
        try {
            return OffsetDateTime.parse(item.path("lastUpdate").asString("")).toInstant();
        } catch (DateTimeParseException _) {
            return Instant.EPOCH;
        }
    }

    /** Translates the items; one without id or name is left out and logged (D10). */
    List<DomeOffering> toOfferings(JsonNode items, Environment environment, DomeSchema schema, int limit) {
        List<DomeOffering> offerings = new ArrayList<>();
        for (JsonNode item : items) {
            String id = item.path("id").asString("");
            String name = item.path(NAME).asString("");
            if (id.isBlank() || name.isBlank()) {
                LOG.warn("DOME gave an offering without id or name; it is left out");
            } else if (offerings.size() < limit) {
                offerings.add(new DomeOffering(
                        id,
                        name,
                        item.path("description").stringValue(null),
                        DomeUrls.offering(environment, id).toString(),
                        contacts(item.path("providerContacts")),
                        properties(item, schema)));
            }
        }
        return offerings;
    }

    private List<Map<String, Object>> contacts(JsonNode contacts) {
        if (!contacts.isArray()) {
            return null;
        }
        return contacts.valueStream()
                .filter(JsonNode::isObject)
                .map(contact -> json.convertValue(contact, new TypeReference<Map<String, Object>>() {}))
                .toList();
    }

    private static Map<String, String> properties(JsonNode item, DomeSchema schema) {
        Map<String, String> properties = new LinkedHashMap<>();
        for (DomeSchema.Field field : schema.fields()) {
            JsonNode value = item.path(field.name());
            if (!value.isMissingNode() && !value.isNull()) {
                properties.put(field.name(), text(value));
            }
        }
        return properties;
    }

    private static String text(JsonNode value) {
        if (value.isArray()) {
            return value.valueStream().map(Tmf620Translator::text).collect(Collectors.joining(", "));
        }
        if (value.isObject() && value.path(NAME).isString()) {
            return value.path(NAME).stringValue();
        }
        return value.isValueNode() ? value.asString() : value.toString();
    }
}
