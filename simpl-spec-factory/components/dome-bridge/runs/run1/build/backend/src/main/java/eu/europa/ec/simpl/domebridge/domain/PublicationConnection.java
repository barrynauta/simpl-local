package eu.europa.ec.simpl.domebridge.domain;

/** The connection used for publication: the name of the credential secret, never its content (AD-08, D36). */
public record PublicationConnection(String credentialSecretName, String publicationSchemaVersion) {}
