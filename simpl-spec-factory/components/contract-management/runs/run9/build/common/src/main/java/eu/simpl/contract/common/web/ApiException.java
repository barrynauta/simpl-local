package eu.simpl.contract.common.web;

import java.util.List;
import java.util.Map;

/** An expected failure that ends a request with a problem answer (D27). */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ProblemType type;
    private final transient List<FieldProblem> errors;
    private final transient Map<String, String> headers;

    public ApiException(ProblemType type, String detail) {
        this(type, detail, List.of(), Map.of());
    }

    public ApiException(ProblemType type, String detail, List<FieldProblem> errors, Map<String, String> headers) {
        super(detail);
        this.type = type;
        this.errors = List.copyOf(errors);
        this.headers = Map.copyOf(headers);
    }

    public static ApiException badRequest(List<FieldProblem> errors) {
        return new ApiException(ProblemType.BAD_REQUEST, "The request is not valid.", errors, Map.of());
    }

    public static ApiException badRequest(String field, String message) {
        return badRequest(List.of(new FieldProblem(field, message)));
    }

    public static ApiException notFound(String detail) {
        return new ApiException(ProblemType.NOT_FOUND, detail);
    }

    public static ApiException conflict(String detail) {
        return new ApiException(ProblemType.CONFLICT, detail);
    }

    public static ApiException forbidden() {
        return new ApiException(ProblemType.FORBIDDEN, "Access denied");
    }

    public static ApiException serverError(String detail) {
        return new ApiException(ProblemType.INTERNAL_SERVER_ERROR, detail);
    }

    public ProblemType type() {
        return type;
    }

    public List<FieldProblem> errors() {
        return errors;
    }

    public Map<String, String> headers() {
        return headers;
    }
}
