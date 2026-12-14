package eu.europa.ec.simpl.offboarding.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** One recorded off-boarding attempt (OB-R13), as read back from the store. */
public record AttemptRecord(
        UUID id,
        UUID participantId,
        ParticipantStatus participantStatus,
        String requestedBy,
        Instant requestedAt,
        Instant finishedAt,
        String reason,
        OffboardingResult result,
        List<CheckOutcome> checks,
        int revokedCredentials,
        int failedRevocations,
        int disabledAccounts,
        List<UUID> disabledUserIds,
        int failedAccounts,
        NotificationState notification,
        boolean recovered,
        ForcedSummary forcedRequest,
        InterruptionReason interruptionReason) {

    /**
     * The forced request of a FORCED attempt.
     *
     * @param id request id
     * @param requestedBy requester
     * @param confirmedBy confirmer
     * @param reason the request's reason
     */
    public record ForcedSummary(UUID id, String requestedBy, String confirmedBy, String reason) {}
}
