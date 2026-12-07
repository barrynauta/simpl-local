package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.Types.CheckOutcome;
import eu.simpl.offboarding.domain.Types.ForcedRequestState;
import eu.simpl.offboarding.domain.Types.ForcedSummary;
import eu.simpl.offboarding.domain.Types.NotificationState;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.Result;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Rows of the store, as the service uses them. */
public final class Records {

    private Records() {
    }

    /** Start entry (operator, time, reason, check outcomes). */
    public record StartEntry(UUID id, UUID participantId, String requestedBy, Instant requestedAt, String reason,
                             List<CheckOutcome> checks, boolean proceeds, UUID lockOwner,
                             ForcedSummary forcedRequest) {
    }

    /** End entry. */
    public record EndEntry(UUID attemptId, UUID participantId, Instant finishedAt, Result result,
                           ParticipantStatus participantStatus, int revokedCredentials, int failedRevocations,
                           List<UUID> disabledUserIds, int failedAccounts, boolean recovered,
                           String interruptionReason) {
    }

    /** A recorded attempt with its notification state, as getOffboarding returns it. */
    public record Attempt(StartEntry start, EndEntry end, NotificationState notification) {
    }

    /** The held e-mail of an attempt (recipient may be null: NO_ADDRESS). */
    public record HeldEmail(String recipient, String organization) {
    }

    /** An outbox entry ready to publish. */
    public record QueuedEmail(UUID attemptId, UUID participantId, String recipient, String subject, String body) {
    }

    /** A forced off-boarding request. */
    public record ForcedRequest(UUID id, UUID participantId, ForcedRequestState state, String reason,
                                UUID basedOnOffboardingId, String requestedBy, Instant requestedAt,
                                Instant expiresAt, String confirmedBy, UUID offboardingId, String cancelledBy) {

        /** State as seen now: a PENDING request past its expiry is EXPIRED (D112). */
        public ForcedRequestState effectiveState(Instant now) {
            if (state == ForcedRequestState.PENDING && !now.isBefore(expiresAt)) {
                return ForcedRequestState.EXPIRED;
            }
            return state;
        }
    }

    /** The latest ended attempt of a participant: its result and checks. */
    public record LatestAttempt(UUID id, Result result, List<CheckOutcome> checks) {
    }

    /** A start entry without end entry, for the recovery job. */
    public record OpenAttempt(UUID id, UUID participantId, boolean forced, Instant requestedAt) {
    }
}
