package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.Enums.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord.ForcedRequestSummary;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The store of the Offboarding service, as interfaces (CODE-11). */
public final class Stores {
    private Stores() {}

    /** The start entry, written before any change (AD-24, M5). */
    public record StartEntry(
            UUID id,
            UUID participantId,
            String requestedBy,
            Instant requestedAt,
            String reason,
            List<CheckOutcome> checks,
            boolean checksPassed,
            ForcedRequestSummary forced,
            String correlationId) {}

    /** The end entry; never changed once written. */
    public record EndEntry(
            UUID attemptId,
            UUID participantId,
            Result result,
            Instant finishedAt,
            ParticipantStatus participantStatus,
            int revokedCredentials,
            int failedRevocations,
            int disabledAccounts,
            List<String> disabledUserIds,
            int failedAccounts,
            boolean recovered,
            String interruptionReason) {}

    /** The e-mail held at the start entry, released at the end (A38). */
    public record HeldEmail(String recipient, String organization) {}

    /** An open attempt the recovery job may close. */
    public record OpenAttempt(StartEntry start, HeldEmail email) {}

    /** What happened to an end entry write. */
    public enum EndWrite {
        WRITTEN,
        ANOTHER_ATTEMPT_COMPLETED
    }

    /** Attempt entries (append only). */
    public interface Attempts {
        void writeStopped(StartEntry start, EndEntry end);

        void writeStart(StartEntry start, HeldEmail email);

        EndWrite writeEnd(EndEntry end, EmailRenderer.Email email);

        Optional<OffboardingRecord> find(UUID participantId, UUID attemptId);

        /** Result and checks of the latest ended attempt of the participant (not void). */
        Optional<OffboardingRecord> latestEnded(UUID participantId);

        /** A recorded attempt of the participant passed its checks (or was a confirmed forced one, AD-04, m22). */
        boolean changeFlowStartedBefore(UUID participantId);

        NotificationState notification(UUID attemptId);

        List<OpenAttempt> openAttempts(Instant triedBefore, int limit);

        void markRecoveryTry(UUID attemptId, Instant at);

        /** Fails when the store cannot be reached. */
        void ping();
    }

    /** The per-participant lock with owner token and expiry (AD-16). */
    public interface Locks {
        boolean tryAcquire(UUID participantId, UUID owner, Duration ttl);

        void release(UUID participantId, UUID owner);

        boolean isHeld(UUID participantId);
    }

    /** Forced off-boarding requests. */
    public interface ForcedRequests {
        /** Records a PENDING request; false when another one is pending. */
        boolean insert(ForcedRequest request, Instant now);

        Optional<ForcedRequest> find(UUID participantId, UUID requestId);

        List<ForcedRequest> list(UUID participantId, int limit);

        boolean pendingExists(UUID participantId, Instant now);

        boolean confirm(UUID requestId, String confirmedBy, UUID offboardingId, Instant now);

        boolean cancel(UUID requestId, String cancelledBy, Instant now);

        int expireDue(Instant now);
    }

    /** One queued e-mail of the outbox. */
    public record OutboxEntry(
            UUID attemptId, UUID eventId, String recipient, String subject, String body, String correlationId) {}

    /** The e-mail outbox (AD-13). */
    public interface Outbox {
        List<OutboxEntry> queued(Instant triedBefore, int limit);

        void markSent(UUID attemptId, Instant at);

        void markFailed(UUID attemptId, Instant at);
    }

    /** The retention purge, through its own role (D123). */
    public interface Retention {
        int purge(Instant cutoff);
    }
}
