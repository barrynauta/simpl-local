package eu.simpl.onboarding.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Stored form of a validation rule tree (CDM ValidationRule with its children). Kept as JSON in
 * validation_rule.definition, and copied into each rule execution as the snapshot (D8).
 */
public record RuleDef(
        UUID id,
        String ruleType,
        String name,
        String description,
        String validSince,
        String validTo,
        Boolean active,
        UUID documentTemplateId,
        Boolean forApproval,
        Boolean required,
        String validationUri,
        List<RuleDef> rules,
        String strategy,
        String eidasPersonType,
        UUID eidasAttributeId,
        String eidasAttributeCondition,
        String eidasAttributeValue,
        Instant createdAt,
        Instant updatedAt) {

    public static final String PRESENCE = "DOCUMENT_PRESENCE_CHECK";
    public static final String CONTENT = "DOCUMENT_CONTENT_CHECK";
    public static final String COMPOSITE = "COMPOSITE";
    public static final String EIDAS = "EIDAS";

    public List<RuleDef> children() {
        return rules == null ? List.of() : rules;
    }

    /** True when the rule is active and today lies in its validity interval (D8 snapshot condition). */
    public boolean isActiveAt(Instant now) {
        if (Boolean.FALSE.equals(active)) {
            return false;
        }
        Instant since = Checks.instant(validSince, "validSince");
        Instant to = Checks.instant(validTo, "validTo");
        return (since == null || !now.isBefore(since)) && (to == null || !now.isAfter(to));
    }

    /** All document template ids the tree refers to. */
    public void collectDocumentTemplates(java.util.Collection<UUID> into) {
        if (documentTemplateId != null) {
            into.add(documentTemplateId);
        }
        for (RuleDef c : children()) {
            c.collectDocumentTemplates(into);
        }
    }

    /** True when this rule or one of its children is an eIDAS rule. */
    public boolean containsEidas() {
        return EIDAS.equals(ruleType) || children().stream().anyMatch(RuleDef::containsEidas);
    }
}
