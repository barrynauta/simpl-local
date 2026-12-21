package eu.simpl.contract.common.web;

/** Fixed problem details (D27): never a stack trace, class name, host or SQL. */
public final class Messages {
    public static final String UNAUTHORIZED = "Missing or invalid credentials";
    public static final String FORBIDDEN = "The caller is not allowed to perform this operation.";
    public static final String NO_PATH = "No resource exists at this path.";
    public static final String METHOD = "The method is not allowed for this resource.";
    public static final String NOT_ACCEPTABLE = "The requested media type cannot be produced.";
    public static final String MEDIA_TYPE = "The request content type is not supported.";
    public static final String TOO_LARGE = "The request body is too large.";
    public static final String VALIDATION = "The request is not valid.";
    public static final String INTERNAL = "An unexpected error occurred. Quote the correlationId when you report it.";
    public static final String DEPENDENCY =
            "A service needed for this request failed or did not answer in time. Please try again later.";
    public static final String STORE = "The data store is not available. Please try again later.";

    private Messages() {}
}
