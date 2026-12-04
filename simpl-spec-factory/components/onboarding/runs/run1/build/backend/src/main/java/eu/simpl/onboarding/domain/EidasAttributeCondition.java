package eu.simpl.onboarding.domain;

import java.util.List;

/** Condition of an eIDAS rule (decision D24). */
public enum EidasAttributeCondition {
    IS_PRESENT,
    CONTAINS;

    /**
     * Tests the values of one attribute. IS_PRESENT: at least one non-empty value. CONTAINS: case-sensitive substring
     * match on any value.
     *
     * @param values the attribute values found in the eIDAS document (empty when the attribute is absent)
     * @param expected the expected substring for CONTAINS, ignored for IS_PRESENT
     * @return true when the condition holds
     */
    public boolean test(List<String> values, String expected) {
        if (this == IS_PRESENT) {
            return values.stream().anyMatch(v -> v != null && !v.isEmpty());
        }
        if (expected == null) {
            return false;
        }
        return values.stream().anyMatch(v -> v != null && v.contains(expected));
    }
}
