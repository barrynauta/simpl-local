package eu.simpl.contract.common;

/** What an operation accepts as request body (D29). */
public enum BodyKind {
    NONE,
    JSON_REQUIRED,
    JSON_OPTIONAL,
    MULTIPART
}
