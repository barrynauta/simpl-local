package eu.simpl.offboarding.support;

/** The validated caller: token subject, whether it holds IATTR_M, and the raw token for the exchange. */
public record Caller(String subject, boolean operator, String token) {}
