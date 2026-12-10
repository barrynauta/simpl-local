package eu.europa.ec.simpl.offboarding.service;

/** The GA operator who calls: token subject and the validated token (for the token exchange). */
public record Operator(String subject, Object token) {}
