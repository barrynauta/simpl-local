package eu.simpl.contract.common;

import java.util.List;

/** The one exception of the component (CODE-43): its error code decides the answer. */
public class ApiException extends RuntimeException {

    public static final String SERVER_ERROR_DETAIL =
            "The request could not be completed. Quote the correlationId when you report it.";

    private final ErrorCode code;
    private final transient List<FieldViolation> violations;

    public ApiException(ErrorCode code, String detail) {
        this(code, detail, List.of(), null);
    }

    public ApiException(ErrorCode code, String detail, List<FieldViolation> violations, Throwable cause) {
        super(detail, cause);
        this.code = code;
        this.violations = List.copyOf(violations);
    }

    public static ApiException badRequest(List<FieldViolation> violations) {
        return new ApiException(ErrorCode.BAD_REQUEST, "The request is not valid.", violations, null);
    }

    public static ApiException badRequest(String field, String message) {
        return badRequest(List.of(new FieldViolation(field, message)));
    }

    public static ApiException forbidden() {
        return new ApiException(ErrorCode.FORBIDDEN, "Access denied");
    }

    public static ApiException notFound(String what) {
        return new ApiException(ErrorCode.NOT_FOUND, what + " not found");
    }

    public static ApiException conflict(String detail) {
        return new ApiException(ErrorCode.CONFLICT, detail);
    }

    public static ApiException serverError(String detail, Throwable cause) {
        return new ApiException(ErrorCode.INTERNAL_SERVER_ERROR, detail, List.of(), cause);
    }

    public ErrorCode code() {
        return code;
    }

    public List<FieldViolation> violations() {
        return violations;
    }
}
