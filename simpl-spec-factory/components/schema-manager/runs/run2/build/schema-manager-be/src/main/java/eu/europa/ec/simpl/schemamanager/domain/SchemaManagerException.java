package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;

/**
 * Base of the application exceptions. Each subclass has one defined handling in the API layer
 * (one problem type and status); the detail is safe to show to the caller.
 */
public abstract class SchemaManagerException extends RuntimeException {

    private final transient List<ValidationIssue> issues;

    /**
     * @param detail detail text for the caller
     * @param issues validation issues, may be empty
     */
    protected SchemaManagerException(String detail, List<ValidationIssue> issues) {
        super(detail);
        this.issues = issues == null ? List.of() : List.copyOf(issues);
    }

    /** @return the detail text for the caller */
    public String detail() {
        return getMessage();
    }

    /** @return the validation issues, empty when none */
    public List<ValidationIssue> issues() {
        return issues;
    }
}
