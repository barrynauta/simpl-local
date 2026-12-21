package eu.simpl.contract.ui.domain;

/** The UI backend's copy of the offer status (D5); TERMINATED means timed out (D15). */
public enum OfferStatus {
    CREATED,
    ACCEPTED,
    REJECTED,
    TERMINATED;

    /** The Contract Manager operation of an offer decision (D8). */
    public String managerOperation() {
        return switch (this) {
            case ACCEPTED -> "accept";
            case REJECTED, TERMINATED -> "reject";
            default -> throw new IllegalArgumentException("Not a decision: " + this);
        };
    }

    public static boolean isDecision(String operation) {
        return ACCEPTED.name().equals(operation) || REJECTED.name().equals(operation);
    }
}
