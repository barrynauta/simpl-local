package eu.simpl.onboarding.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The stored form of a validation rule, composite children included. A rule execution keeps a copy of it taken at
 * request creation (decision D8), so the evaluation never reads the template again.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RuleDefinition(
        UUID id,
        RuleType ruleType,
        String name,
        String description,
        Instant validSince,
        Instant validTo,
        Boolean active,
        Boolean forApproval,
        Boolean required,
        UUID documentTemplateId,
        String validationUri,
        CompositeStrategy strategy,
        List<RuleDefinition> rules,
        EidasPersonType eidasPersonType,
        UUID eidasAttributeId,
        EidasAttributeCondition eidasAttributeCondition,
        String eidasAttributeValue,
        Instant creationTimestamp,
        Instant updateTimestamp) {

    public static final int MIN_CHILDREN = 2;
    public static final int MAX_CHILDREN = 10;
    public static final int MAX_DEPTH = 3;

    public List<RuleDefinition> children() {
        return rules == null ? List.of() : rules;
    }

    /**
     * The nesting depth: 1 for a leaf rule or a composite of leaves, plus one per composite level below.
     *
     * @return the depth
     */
    public int depth() {
        if (ruleType != RuleType.COMPOSITE) {
            return 1;
        }
        int deepest = 0;
        for (RuleDefinition child : children()) {
            if (child.ruleType() == RuleType.COMPOSITE) {
                deepest = Math.max(deepest, child.depth());
            }
        }
        return 1 + deepest;
    }

    /**
     * Every document template the rule tree checks, in tree order.
     *
     * @return the document template ids
     */
    public List<UUID> documentTemplateIds() {
        List<UUID> ids = new ArrayList<>();
        collect(ids);
        return ids;
    }

    private void collect(List<UUID> ids) {
        if (documentTemplateId != null && !ids.contains(documentTemplateId)) {
            ids.add(documentTemplateId);
        }
        for (RuleDefinition child : children()) {
            child.collect(ids);
        }
    }

    /**
     * Tells whether a composite has between 2 and 10 children at every level.
     *
     * @return true when the child counts are within the limits of decision D8
     */
    public boolean childCountsValid() {
        if (ruleType != RuleType.COMPOSITE) {
            return true;
        }
        int count = children().size();
        if (count < MIN_CHILDREN || count > MAX_CHILDREN) {
            return false;
        }
        return children().stream().allMatch(RuleDefinition::childCountsValid);
    }
}
