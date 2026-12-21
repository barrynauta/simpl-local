package eu.simpl.contract.common.web;

/** One invalid field of a 400 answer (D27 'errors'). */
public record FieldProblem(String field, String message) {}
