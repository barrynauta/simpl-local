package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.InterruptionReason;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Append-only attempt entries (AD-12, AD-24): a start entry and an end entry, never changed. */
public interface AttemptStore {

    /**
     * The start entry of an attempt.
     *
     * @param id attempt id
     * @param participantId participant
     * @param requestedBy operator (token subject)
     * @param requestedAt when the operator started it
     * @param reason the operator's reason
     * @param checks check outcomes (empty for a repeat)
     * @param forced the forced request, or null
     * @param lockToken the owner token of the participant lock
     */
    record Start(
            UUID id,
            UUID participantId,
            String requestedBy,
            Instant requestedAt,
            String reason,
            List<CheckOutcome> checks,
            AttemptRecord.ForcedSummary forced,
            UUID lockToken) {}

    /**
     * The end entry of an attempt.
     *
     * @param attemptId attempt id
     * @param participantId participant
     * @param result result, or null for a void closure
     * @param participantStatus status of the participant when it ended
     * @param finishedAt when it ended
     * @param revoked revoked credentials
     * @param failedRevocations failed revocations
     * @param disabledUserIds disabled Tier 1 accounts
     * @param failedAccounts accounts that could not be disabled
     * @param recovered closed by the recovery job
     * @param interruptionReason why it was interrupted by another attempt, or null
     */
    record End(
            UUID attemptId,
            UUID participantId,
            OffboardingResult result,
            ParticipantStatus participantStatus,
            Instant finishedAt,
            int revoked,
            int failedRevocations,
            List<UUID> disabledUserIds,
            int failedAccounts,
            boolean recovered,
            InterruptionReason interruptionReason) {}

    /**
     * An attempt with a start entry and no end entry.
     *
     * @param start its start entry
     * @param lockExpired the lock it held has expired or is gone
     */
    record Open(Start start, boolean lockExpired) {}

    /** Writes start and end of a STOPPED attempt in one go, with the confirmation of a forced request if any. */
    void writeStopped(Start start, End end, ForcedRequestStore.Confirmation confirmation);

    /** Writes the start entry and holds the e-mail outbox entry in one transaction (AD-24). */
    void writeStart(Start start, OutboxStore.Held held, ForcedRequestStore.Confirmation confirmation);

    /** Writes the end entry; releases or drops the held outbox entry in the same transaction. */
    void writeEnd(End end, OutboxStore.Release release);

    /** Closes a start entry as void: not an attempt, not returned (AD-24). */
    void writeVoid(UUID attemptId, UUID participantId, Instant at);

    Optional<AttemptRecord> find(UUID participantId, UUID attemptId);

    boolean hasEnd(UUID attemptId);

    /** The latest recorded attempt of a participant, by requestedAt. */
    Optional<AttemptRecord> latest(UUID participantId);

    /** A recorded attempt of the participant passed its checks, or a forced request was confirmed (AD-04, m22). */
    boolean checksPassedBefore(UUID participantId);

    /** Open attempts after the given id, in id order, at most limit (keyset paging, REG-005). */
    List<Open> openAfter(UUID afterId, int limit, Instant startedBefore);

    long count();
}
