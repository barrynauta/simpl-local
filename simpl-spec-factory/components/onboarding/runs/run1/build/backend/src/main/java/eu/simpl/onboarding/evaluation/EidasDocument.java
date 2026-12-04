package eu.simpl.onboarding.evaluation;

import eu.simpl.onboarding.api.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.api.Dtos.EidasAttributeWithValueDto;
import eu.simpl.onboarding.integration.Json;
import eu.simpl.onboarding.reference.EidasCatalogue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads an eIDAS document as received from the Tier 1 authentication provider (decision D18). Accepted shapes: an
 * object with an attribute list (attributes, eidasAttributes or content), a bare list, or an object that maps
 * attribute keys (id, URI or friendly name) to a value or a list of values. Each list entry has the structure of
 * EidasAttributeWithValue: a key (id, uri, friendlyName or name) and a value (text or list of texts).
 */
public final class EidasDocument {

    /** One attribute with its values; catalogue is empty for attributes the catalogue does not know. */
    public record Attribute(String key, Optional<EidasAttributeDto> catalogue, List<String> values) {}

    private final List<Attribute> attributes;

    private EidasDocument(List<Attribute> attributes) {
        this.attributes = attributes;
    }

    public List<Attribute> attributes() {
        return attributes;
    }

    /**
     * Parses and validates a document.
     *
     * @param bytes the raw document
     * @param mapper the JSON mapper
     * @param catalogue the eIDAS attribute catalogue
     * @return the document, or empty when it is not valid
     */
    public static Optional<EidasDocument> parse(byte[] bytes, JsonMapper mapper, EidasCatalogue catalogue) {
        JsonNode root;
        try {
            root = mapper.readTree(bytes);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        if (root == null || !(root.isObject() || root.isArray())) {
            return Optional.empty();
        }
        JsonNode list = Json.array(root, "attributes", "eidasAttributes", "content");
        JsonNode map = root.isObject()
                        && root.has("attributes")
                        && root.get("attributes").isObject()
                ? root.get("attributes")
                : root;
        List<Attribute> result = list != null ? fromList(list, catalogue) : fromMap(map, catalogue);
        return result == null ? Optional.empty() : Optional.of(new EidasDocument(result));
    }

    private static List<Attribute> fromList(JsonNode list, EidasCatalogue catalogue) {
        List<Attribute> result = new ArrayList<>();
        for (JsonNode item : list) {
            if (!item.isObject()) {
                return null;
            }
            String key = firstText(item, "id", "uri", "friendlyName", "name");
            JsonNode valueNode = item.has("value") ? item.get("value") : item.get("values");
            if (key == null || !isValue(valueNode)) {
                return null;
            }
            Optional<EidasAttributeDto> known = Optional.<EidasAttributeDto>empty();
            for (String field : List.of("id", "uri", "friendlyName", "name")) {
                known = catalogue.byKey(Json.text(item.get(field)));
                if (known.isPresent()) {
                    break;
                }
            }
            result.add(new Attribute(key, known, Json.texts(valueNode)));
        }
        return result;
    }

    private static List<Attribute> fromMap(JsonNode root, EidasCatalogue catalogue) {
        if (!root.isObject()) {
            return null;
        }
        List<Attribute> result = new ArrayList<>();
        for (Map.Entry<String, JsonNode> entry : root.properties()) {
            if (!isValue(entry.getValue())) {
                return null;
            }
            result.add(new Attribute(entry.getKey(), catalogue.byKey(entry.getKey()), Json.texts(entry.getValue())));
        }
        return result;
    }

    private static boolean isValue(JsonNode node) {
        if (node == null) {
            return false;
        }
        if (node.isNull() || node.isValueNode()) {
            return true;
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (!item.isValueNode()) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private static String firstText(JsonNode item, String... names) {
        for (String name : names) {
            String value = Json.text(item.get(name));
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    /**
     * The values of a catalogue attribute.
     *
     * @param attributeId the catalogue id
     * @return the values (empty when absent)
     */
    public List<String> valuesOf(UUID attributeId) {
        List<String> values = new ArrayList<>();
        for (Attribute attribute : attributes) {
            if (attribute.catalogue().map(c -> c.id().equals(attributeId)).orElse(false)) {
                values.addAll(attribute.values());
            }
        }
        return values;
    }

    /**
     * The attributes as published EidasAttributeWithValue items; multiple values are joined with ', '.
     *
     * @return the list
     */
    public List<EidasAttributeWithValueDto> asDtos() {
        Map<String, EidasAttributeWithValueDto> out = new LinkedHashMap<>();
        for (Attribute a : attributes) {
            String value = String.join(", ", a.values());
            EidasAttributeWithValueDto dto = a.catalogue()
                    .map(c -> new EidasAttributeWithValueDto(
                            c.id(),
                            c.uri(),
                            c.friendlyName(),
                            c.humanReadableName(),
                            c.category(),
                            c.personType(),
                            value))
                    .orElse(new EidasAttributeWithValueDto(null, null, a.key(), a.key(), null, null, value));
            out.putIfAbsent(a.key(), dto);
        }
        return List.copyOf(out.values());
    }
}
