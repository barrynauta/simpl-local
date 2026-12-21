package eu.simpl.contract.common;

/** One invalid field of a 400 answer (D27). */
public record FieldError(String field, String message) {}
