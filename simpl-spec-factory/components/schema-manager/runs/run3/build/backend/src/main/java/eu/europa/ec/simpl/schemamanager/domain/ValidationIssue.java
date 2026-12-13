package eu.europa.ec.simpl.schemamanager.domain;

/**
 * A validation issue (glossary): an error in Problem.issues or a warning in validationWarnings.
 *
 * @param code machine-readable code
 * @param description human-readable description
 * @param location location in the schema definition
 */
public record ValidationIssue(String code, String description, String location) {}
