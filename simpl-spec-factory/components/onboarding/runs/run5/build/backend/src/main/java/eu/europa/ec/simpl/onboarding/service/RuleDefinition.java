package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.domain.CompositeStrategy;
import eu.europa.ec.simpl.onboarding.domain.EidasCondition;
import eu.europa.ec.simpl.onboarding.domain.EidasPersonType;
import eu.europa.ec.simpl.onboarding.domain.RuleType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The snapshot of one rule tree taken at request creation (D8): the rule as it was, with its document template resolved
 * to the request's own document slot. Stored as JSON in rule_snapshot.definition.
 */
public record RuleDefinition(
        RuleType type,
        String name,
        UUID documentId,
        String validationUri,
        CompositeStrategy strategy,
        List<RuleDefinition> children,
        UUID eidasAttributeId,
        EidasPersonType personType,
        EidasCondition condition,
        String value) {

    public List<UUID> documentIds() {
        List<UUID> ids = new ArrayList<>();
        collect(this, ids);
        return ids;
    }

    private static void collect(RuleDefinition d, List<UUID> ids) {
        if (d.documentId() != null && !ids.contains(d.documentId())) {
            ids.add(d.documentId());
        }
        if (d.children() != null) {
            d.children().forEach(c -> collect(c, ids));
        }
    }
}
