package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;

/**
 * Base application exception: every failure the API answers with a defined problem (CODE-36). The
 * handler turns it into application/problem+json with the type, title and detail.
 */
public class ProblemException extends RuntimeException {

    private final transient ProblemType problemType;
    private final transient List<ValidationIssue> issues;

    public ProblemException(ProblemType problemType, String detail) {
        this(problemType, detail, List.of(), null);
    }

    public ProblemException(ProblemType problemType, String detail, List<ValidationIssue> issues) {
        this(problemType, detail, issues, null);
    }

    public ProblemException(ProblemType problemType, String detail, List<ValidationIssue> issues, Throwable cause) {
        super(detail, cause);
        this.problemType = problemType;
        this.issues = issues == null ? List.of() : List.copyOf(issues);
    }

    public ProblemType problemType() {
        return problemType;
    }

    public List<ValidationIssue> issues() {
        return issues;
    }

    public static ProblemException badRequest(String detail) {
        return new ProblemException(ProblemType.BAD_REQUEST, detail);
    }

    public static ProblemException badRequest(String detail, List<ValidationIssue> issues) {
        return new ProblemException(ProblemType.BAD_REQUEST, detail, issues);
    }

    public static ProblemException notFound(String detail) {
        return new ProblemException(ProblemType.NOT_FOUND, detail);
    }

    public static ProblemException ianaNotFound(String detail) {
        return new ProblemException(ProblemType.IANA_NOT_FOUND, detail);
    }

    public static ProblemException conflict(String detail) {
        return new ProblemException(ProblemType.CONFLICT, detail);
    }
}
