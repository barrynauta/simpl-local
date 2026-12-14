package eu.europa.ec.simpl.offboarding.store;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The store of attempt entries, forced requests, the per-participant lock and the outbox. */
public interface OffboardingStore {

    /** Append-only writes. The application role may insert but not update or delete. */
    void insertStart(AttemptStartRow row);

    void insertEnd(AttemptEndRow row);

    /** A STOPPED attempt: its start and end entry are written in one transaction (M5). */
    void writeStopped(AttemptStartRow start, AttemptEndRow end);

    /**
     * The start entry and the held e-mail outbox entry (when the participant has an address), in one
     * transaction (M5). outbox is null for a participant without a registered contact address.
     */
    void writeStartAndOutbox(AttemptStartRow start, OutboxRow outbox);

    /**
     * The end entry and, in the same transaction, the outbox release or drop. release true turns a
     * HELD entry into QUEUED with the rendered subject and body; release false drops the held entry
     * (the attempt did not complete, so no e-mail is sent).
     */
    void writeEndAndRelease(AttemptEndRow end, UUID attemptId, String subject, String body, boolean release);

    /** Closes a start entry as void and drops its held outbox entry (nothing changed, AD-24). */
    void voidStart(AttemptEndRow voidEnd);

    Optional<AttemptStartRow> findStart(UUID attemptId);

    Optional<AttemptEndRow> findEnd(UUID attemptId);

    /** The latest non-void end entry of the participant, or empty when none exists. */
    Optional<AttemptEndRow> findLatestEnd(UUID participantId);

    /** Start entries without an end entry, oldest first, paged (REG-005). */
    List<AttemptStartRow> findOpenStarts(int offset, int limit);

    /** True when a COMPLETED or FORCED end entry already exists for the participant. */
    boolean hasCompletedOrForcedEnd(UUID participantId);

    /** True when a non-void attempt of the participant passed its checks (result not STOPPED). */
    boolean hasPassedAttempt(UUID participantId);

    /** True when a forced request of the participant was confirmed. */
    boolean hasConfirmedForcedRequest(UUID participantId);

    /** Forced requests. */
    void insertForcedRequest(ForcedRequestRow row);

    Optional<ForcedRequestRow> findForcedRequest(UUID id);

    List<ForcedRequestRow> findForcedRequestsByParticipant(UUID participantId);

    Optional<ForcedRequestRow> findPendingForcedRequest(UUID participantId);

    void markForcedRequestConfirmed(UUID id, String confirmedBy, UUID offboardingId);

    void markForcedRequestCancelled(UUID id, String cancelledBy);

    /** Marks every PENDING request past its expiry as EXPIRED; returns the ids it changed. */
    List<UUID> expireForcedRequests(Instant now);

    /** Outbox. */
    void insertOutbox(OutboxRow row);

    Optional<OutboxRow> findOutbox(UUID attemptId);

    void releaseOutbox(UUID attemptId, String subject, String body);

    void markOutboxSent(UUID attemptId);

    void deleteOutbox(UUID attemptId);

    List<OutboxRow> findQueuedOutbox(int offset, int limit);

    /** Per-participant lock. Acquire returns true when the lock was taken or an expired one taken over. */
    boolean acquireLock(UUID participantId, String owner, Instant lockUntil, Instant now);

    void releaseLock(UUID participantId, String owner);

    boolean isLockHeld(UUID participantId, Instant now);
}
