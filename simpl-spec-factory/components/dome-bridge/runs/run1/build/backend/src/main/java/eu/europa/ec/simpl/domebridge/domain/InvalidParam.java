package eu.europa.ec.simpl.domebridge.domain;

/** One field of a request that is not valid, and why. */
public record InvalidParam(String name, String reason) {}
