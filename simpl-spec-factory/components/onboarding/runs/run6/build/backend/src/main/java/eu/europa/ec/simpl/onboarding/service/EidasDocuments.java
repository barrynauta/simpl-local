package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.EidasAttributeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.EidasAttributeWithValueDto;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** The stored eIDAS document: the fetched attributes matched to the catalogue, kept as a JSON array (D24). */
@Component
public class EidasDocuments {

    private final EidasCatalogue catalogue;
    private final JsonMapper json;

    public EidasDocuments(EidasCatalogue catalogue, JsonMapper json) {
        this.catalogue = catalogue;
        this.json = json;
    }

    /** Matches fetched name/value pairs to the catalogue; names the catalogue does not know are dropped. */
    public List<EidasAttributeWithValueDto> match(Map<String, String> fetched) {
        Map<UUID, EidasAttributeWithValueDto> out = new LinkedHashMap<>();
        fetched.forEach((name, value) ->
                catalogue.byName(name).ifPresent(a -> out.putIfAbsent(a.id(), with(a, value))));
        return new ArrayList<>(out.values());
    }

    private static EidasAttributeWithValueDto with(EidasAttributeDto a, String value) {
        return new EidasAttributeWithValueDto(
                a.id(), a.uri(), a.friendlyName(), a.humanReadableName(), a.category(), a.personType(), value);
    }

    public byte[] toContent(List<EidasAttributeWithValueDto> attributes) {
        return json.writeValueAsString(attributes).getBytes(StandardCharsets.UTF_8);
    }

    public List<EidasAttributeWithValueDto> fromContent(byte[] content) {
        if (content == null || content.length == 0) {
            return List.of();
        }
        try {
            return json.readValue(content, new TypeReference<List<EidasAttributeWithValueDto>>() {});
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    public Map<UUID, String> valuesById(byte[] content) {
        Map<UUID, String> out = new LinkedHashMap<>();
        for (EidasAttributeWithValueDto a : fromContent(content)) {
            if (a.id() != null) {
                out.put(a.id(), a.value());
            }
        }
        return out;
    }
}
