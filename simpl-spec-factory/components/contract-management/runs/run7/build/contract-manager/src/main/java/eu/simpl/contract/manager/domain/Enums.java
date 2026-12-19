package eu.simpl.contract.manager.domain;

/** Value sets of the glossary state tables (D5, D7, D16). */
public final class Enums {
    private Enums() {}

    /** Whether this instance holds the usage contract as Provider or as Consumer (D2). */
    public enum Side {
        PROVIDER,
        CONSUMER;

        public Side other() {
            return this == PROVIDER ? CONSUMER : PROVIDER;
        }
    }

    /** establishmentStatus (D5). */
    public enum EstablishmentStatus {
        INITIATED,
        CREATED,
        FINALIZING,
        FINALIZED,
        TERMINATED;

        public boolean isFinal() {
            return this == FINALIZED || this == TERMINATED;
        }
    }

    /** lifecycleStatus (D5). */
    public enum LifecycleStatus {
        PENDING,
        ACTIVE,
        SUSPENDED,
        REVOKED,
        TERMINATED
    }

    /** processStatus (D5). */
    public enum ProcessStatus {
        NONE,
        ACCEPTED,
        REVOCATION_REQUESTED,
        REVOCATION_PENDING,
        REACTIVATION_REQUESTED,
        REACTIVATION_PENDING
    }

    /** offerStatus in the Contract Manager (D5); on the connector-facing wire ACCEPTED is APPROVED (D8). */
    public enum OfferStatus {
        CREATED,
        ACCEPTED,
        REJECTED;

        public String wire() {
            return this == ACCEPTED ? "APPROVED" : name();
        }
    }

    /** Validation result (D16). */
    public enum ValidationResult {
        PENDING,
        SUCCESS,
        REJECTED,
        FAILED
    }

    /** Lifecycle actions (D7). */
    public enum LifecycleAction {
        REQUEST_REVOCATION,
        ACCEPT_REVOCATION,
        REJECT_REVOCATION,
        SUSPEND,
        REQUEST_REACTIVATION,
        REACTIVATE,
        TERMINATE;

        /** Reason required for five actions (D22). */
        public boolean reasonRequired() {
            return this != ACCEPT_REVOCATION && this != REACTIVATE;
        }
    }

    /** Who made the latest lifecycle request, seen from this side. */
    public enum RequestedBy {
        SELF,
        COUNTERPARTY
    }

    /** Connector notification types (D13, D39, D40, D41). */
    public enum NotificationType {
        EXISTENCE_CHECK_COMPLETED,
        OFFER_CREATED,
        USAGE_CONTRACT_OFFER_SIGNED,
        USAGE_CONTRACT_SIGNED,
        USAGE_CONTRACT_CONFIRMED,
        VALIDATION_FAILED,
        NEGOTIATION_TERMINATED
    }
}
