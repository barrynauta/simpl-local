package eu.europa.ec.simpl.offboarding.domain;

/** A decided error answer of the API: a problem type and the occurrence message. */
public class ApiProblem extends RuntimeException {

    private final ProblemType type;

    public ApiProblem(ProblemType type, String detail) {
        super(detail);
        this.type = type;
    }

    public ApiProblem(ProblemType type, String detail, Throwable cause) {
        super(detail, cause);
        this.type = type;
    }

    public ProblemType type() {
        return type;
    }

    public static ApiProblem notFound(String detail) {
        return new ApiProblem(ProblemType.RESOURCE_NOT_FOUND, detail);
    }

    public static ApiProblem invalidState(String detail) {
        return new ApiProblem(ProblemType.INVALID_STATE, detail);
    }

    public static ApiProblem inUse(String detail) {
        return new ApiProblem(ProblemType.RESOURCE_IN_USE, detail);
    }

    public static ApiProblem unavailable(String detail, Throwable cause) {
        return new ApiProblem(ProblemType.DEPENDENCY_UNAVAILABLE, detail, cause);
    }

    public static ApiProblem invalidInput(String detail) {
        return new ApiProblem(ProblemType.INVALID_INPUT, detail);
    }
}
