package eu.simpl.contract.common;

import java.util.List;
import java.util.Map;

/** The one exception type that becomes an RFC 9457 problem answer (D27). */
public class ApiException extends RuntimeException {

    private final ProblemType type;
    private final List<FieldError> errors;
    private final transient Map<String, String> headers;

    public ApiException(ProblemType type, String detail) {
        this(type, detail, List.of(), Map.of());
    }

    public ApiException(ProblemType type, String detail, List<FieldError> errors, Map<String, String> headers) {
        super(detail);
        this.type = type;
        this.errors = List.copyOf(errors);
        this.headers = Map.copyOf(headers);
    }

    public ProblemType type() {
        return type;
    }

    public List<FieldError> errors() {
        return errors;
    }

    public Map<String, String> headers() {
        return headers;
    }

    public static ApiException badRequest(String detail, List<FieldError> errors) {
        return new ApiException(ProblemType.BAD_REQUEST, detail, errors, Map.of());
    }

    public static ApiException badRequest(String field, String message) {
        return badRequest("Invalid request", List.of(new FieldError(field, message)));
    }

    public static ApiException notFound(String detail) {
        return new ApiException(ProblemType.NOT_FOUND, detail);
    }

    public static ApiException conflict(String detail) {
        return new ApiException(ProblemType.CONFLICT, detail);
    }

    public static ApiException forbidden(String detail) {
        return new ApiException(ProblemType.FORBIDDEN, detail);
    }

    public static ApiException internal(String detail) {
        return new ApiException(ProblemType.INTERNAL_SERVER_ERROR, detail);
    }

    public static ApiException unauthorized() {
        return new ApiException(ProblemType.UNAUTHORIZED, "Missing or invalid credentials");
    }
}
