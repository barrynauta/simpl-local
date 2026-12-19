package eu.simpl.contract.common.web;

import java.util.List;

/** A failure answered with a problem response (D27). */
public class ApiException extends RuntimeException {
    private final ProblemType type;
    private final transient List<FieldError> errors;

    public ApiException(ProblemType type, String detail) {
        this(type, detail, List.of());
    }

    public ApiException(ProblemType type, String detail, List<FieldError> errors) {
        super(detail);
        this.type = type;
        this.errors = List.copyOf(errors);
    }

    public ProblemType type() {
        return type;
    }

    public List<FieldError> errors() {
        return errors;
    }

    public static ApiException badRequest(String field, String message) {
        return new ApiException(ProblemType.BAD_REQUEST, Messages.VALIDATION, List.of(new FieldError(field, message)));
    }

    public static ApiException notFound(String detail) {
        return new ApiException(ProblemType.NOT_FOUND, detail);
    }

    public static ApiException conflict(String detail) {
        return new ApiException(ProblemType.CONFLICT, detail);
    }

    public static ApiException internal(String detail) {
        return new ApiException(ProblemType.INTERNAL_SERVER_ERROR, detail);
    }
}
