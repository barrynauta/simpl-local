package eu.simpl.onboarding.common;

/** Occurrence messages that the criteria quote (decision D4: they go in detail). */
public final class Messages {

    public static final String OPERATION_NOT_PERMITTED = "Operation not permitted";
    public static final String MISSING_MANDATORY_DOCUMENTS = "Missing mandatory documents";
    public static final String NO_FAULT_EXECUTIONS = "Validation rule executions in FAULT status not found";
    public static final String ONLY_EIDAS_USERS = "Only users authenticated via eIDAS can upload this document";
    public static final String ONLY_EIDAS_DOCUMENT = "This operation is allowed only on a document of type eIDAS";
    public static final String EIDAS_NOT_UPLOADED =
            "eIDAS attributes are available only after the upload of an eIDAS document";
    public static final String EIDAS_ONLY_ON_EIDAS_DOCUMENTS =
            "eIDAS attributes are available only on documents of type eIDAS";
    public static final String EIDAS_DISABLED = "eIDAS Login feature disabled";
    public static final String ONE_EIDAS_TEMPLATE =
            "There can be only one document template of type eIDAS for each onboarding template";
    public static final String RULE_TYPE_IMMUTABLE = "The rule type cannot be modified";
    public static final String DUPLICATE_ORGANISATION =
            "It is not possible to create multiple onboarding requests with the same organisation name";
    public static final String REQUEST_NOT_FOUND = "Onboarding request does not exist";
    public static final String NO_IDENTITY_ATTRIBUTES = "The onboarding request has no identity attributes";
    public static final String NO_TEMPLATE_FOR_TYPE =
            "No onboarding procedure template is defined for the selected participant type";

    private Messages() {}
}
