package eu.simpl.onboarding.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.json.JsonMapper;

/**
 * A validation rule as copied into a request at creation (D8 snapshot). Leaf rules point at the request document
 * made from their document template; composite rules carry their children.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RuleSnapshot(UUID ruleId, String ruleType, String name, String description, UUID documentId,
                           String validationUri, String strategy, String eidasPersonType, UUID eidasAttributeId,
                           String eidasCondition, String eidasValue, List<RuleSnapshot> children) {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    public String toJson() {
        return MAPPER.writeValueAsString(this);
    }

    public static RuleSnapshot fromJson(String json) {
        return MAPPER.readValue(json, RuleSnapshot.class);
    }

    /** Every request document the rule (or a descendant) checks. */
    public List<UUID> documentIds() {
        if (children == null || children.isEmpty()) {
            return documentId == null ? List.of() : List.of(documentId);
        }
        return children.stream().flatMap(c -> c.documentIds().stream()).distinct().toList();
    }
}
