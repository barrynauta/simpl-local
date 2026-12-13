package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;

/** A request or a schema definition that is not valid: 400 Bad Request. */
public class InvalidRequestException extends SchemaManagerException {

    /** @param detail detail text */
    public InvalidRequestException(String detail) {
        super(detail, List.of());
    }

    /**
     * @param detail detail text
     * @param issues the validation issues
     */
    public InvalidRequestException(String detail, List<ValidationIssue> issues) {
        super(detail, issues);
    }
}
