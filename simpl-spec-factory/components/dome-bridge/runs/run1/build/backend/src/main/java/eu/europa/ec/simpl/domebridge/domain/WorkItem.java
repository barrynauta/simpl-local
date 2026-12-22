package eu.europa.ec.simpl.domebridge.domain;

/**
 * A persisted piece of work on DOME (AD-07). It is held by one replica at a time through a lease.
 *
 * @param aiServiceId the AI service, null for a deactivation
 * @param payload the mapped TMF620 body, only for PUBLISH and ALIGN
 * @param attempts tries made, the current one included
 * @param lookupAttempts tries of the look-up after the last create, before FAILED is recorded (V22)
 * @param createSent this work item sent a create to DOME
 * @param lastError why the last try failed
 * @param sweepStarted the deactivation has ordered its withdrawals
 * @param audited the end of the work gets its own audit entry
 * @param requestedBy the user or service account that asked for the work
 * @param leaseOwner token of the current lease
 */
public record WorkItem(
        long id,
        Kind kind,
        String aiServiceId,
        String payload,
        int attempts,
        int lookupAttempts,
        boolean createSent,
        String lastError,
        boolean sweepStarted,
        boolean audited,
        String requestedBy,
        String correlationId,
        String leaseOwner) {

    /** What the work does; the action is the operationId for the audit entry. */
    public enum Kind {
        PUBLISH("publishOffering"),
        ALIGN("alignOffering"),
        WITHDRAW("withdrawOffering"),
        DEACTIVATE("deactivateOnboarding");

        private final String action;

        Kind(String action) {
            this.action = action;
        }

        public String action() {
            return action;
        }
    }
}
