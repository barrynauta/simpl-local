package eu.europa.ec.simpl.onboarding.error;

/** Texts the criteria quote; tests compare them, so they live in one place. */
public final class Messages {

    public static final String OPERATION_NOT_PERMITTED = "Operation not permitted";
    public static final String MISSING_MANDATORY_DOCUMENTS = "Missing mandatory documents";
    public static final String EIDAS_LOGIN_REQUIRED = "Only users authenticated via eIDAS can upload this document";
    public static final String FETCH_ONLY_ON_EIDAS = "This operation is allowed only on a document of type eIDAS";
    public static final String ATTRIBUTES_ONLY_ON_EIDAS =
            "eIDAS attributes are available only on documents of type eIDAS";
    public static final String EIDAS_DISABLED = "eIDAS Login feature disabled";
    public static final String ONE_EIDAS_DOCUMENT =
            "There can be only one document template of type eIDAS for each onboarding template";
    public static final String DOCUMENT_TEMPLATE_IN_USE =
            "The document template cannot be deleted because it is linked to validation rules";
    public static final String NO_FAULT_EXECUTIONS = "Validation rule executions in FAULT status not found";
    public static final String DUPLICATE_ORGANISATION =
            "It is not possible to create multiple onboarding requests with the same organisation name";
    public static final String RULE_TYPE_IMMUTABLE = "The rule type cannot be modified";
    public static final String DOCUMENT_TYPE_IMMUTABLE = "The document template type cannot be updated";
    public static final String MIME_NOT_SUPPORTED = "Mime type not supported";
    public static final String NO_ROLES = "The user does not have the roles to perform the operation";
    public static final String CONTENT_MISMATCH = "The document content does not match the mime type of the document";

    private Messages() {}
}
