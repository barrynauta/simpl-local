package eu.simpl.contract.common;

/** One invalid field of a 400 answer (D27 'errors'). */
public record FieldViolation(String field, String message) {}
