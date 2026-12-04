package eu.simpl.onboarding.domain;

/** The kind of validation rule (glossary 'rule type'). */
public enum RuleType {
    DOCUMENT_CONTENT_CHECK,
    DOCUMENT_PRESENCE_CHECK,
    COMPOSITE,
    EIDAS;

    /** Every rule type except COMPOSITE checks exactly one document. */
    public boolean needsDocumentTemplate() {
        return this != COMPOSITE;
    }
}
