package eu.europa.ec.simpl.offboarding.domain;

import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;

/** A credential of a participant as the Identity Provider lists it. */
public record Credential(String credentialId, CredentialStatus status) {}
