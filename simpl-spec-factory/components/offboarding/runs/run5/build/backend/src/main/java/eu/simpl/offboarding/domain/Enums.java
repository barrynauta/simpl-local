package eu.simpl.offboarding.domain;

/** Value sets of the decided contract (glossary, offboarding-v1.yaml). */
public final class Enums {
  private Enums() {}

  public enum Check { ACTIVE_CONTRACTS, ACTIVE_RESOURCE_DESCRIPTIONS }

  public enum Outcome { PASSED, FAILED, NOT_POSSIBLE, NOT_APPLICABLE }

  public enum Result { COMPLETED, FORCED, STOPPED, INTERRUPTED }

  public enum ParticipantStatus { ACTIVE, OFFBOARDING, OFFBOARDED }

  public enum CredentialStatus { VALID, SUSPENDED, REVOKED, EXPIRED }

  public enum RequestState { PENDING, CONFIRMED, CANCELLED, EXPIRED }

  public enum NotificationState { NOT_APPLICABLE, QUEUED, SENT, NO_ADDRESS }

  public enum ParticipantRole { PROVIDER, CONSUMER }
}
