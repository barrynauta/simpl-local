package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.Types.ForcedRequestState;
import eu.simpl.offboarding.domain.Types.NotificationState;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.Result;
import eu.simpl.offboarding.store.Records.Attempt;
import eu.simpl.offboarding.store.Records.EndEntry;
import eu.simpl.offboarding.store.Records.ForcedRequest;
import eu.simpl.offboarding.store.Records.HeldEmail;
import eu.simpl.offboarding.store.Records.LatestAttempt;
import eu.simpl.offboarding.store.Records.OpenAttempt;
import eu.simpl.offboarding.store.Records.QueuedEmail;
import eu.simpl.offboarding.store.Records.StartEntry;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** The Offboarding service's own store (E104). Attempt entries are only ever inserted. */
@Repository
public class OffboardingStore {

    private static final String ATTEMPT_COLUMNS = """
            s.id, s.participant_id, s.requested_by, s.requested_at, s.reason, s.checks::text AS checks, s.proceeds,
            s.lock_owner, s.forced_request::text AS forced_request, e.finished_at, e.result, e.participant_status,
            e.revoked_credentials, e.failed_revocations, e.disabled_user_ids::text AS disabled_user_ids,
            e.failed_accounts, e.recovered, e.interruption_reason, o.state AS mail_state
            """;

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final TransactionTemplate jobTx;

    public OffboardingStore(JdbcClient jdbc, PlatformTransactionManager transactions) {
        this.jdbc = jdbc;
        this.tx = new TransactionTemplate(transactions);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.jobTx = new TransactionTemplate(transactions);
    }

    private <T> T inTx(Supplier<T> work) {
        return tx.execute(status -> work.get());
    }

    // ---------------------------------------------------------------- attempts

    /** A STOPPED attempt is written in one go (AD-24). */
    public void insertStopped(StartEntry start, EndEntry end) {
        inTx(() -> {
            insertStartRow(start);
            insertEndRow(end, false);
            return null;
        });
    }

    /** Start entry plus the held e-mail outbox entry, before any change (AD-24, M5). */
    public void insertStart(StartEntry start, HeldEmail email) {
        inTx(() -> {
            insertStartRow(start);
            jdbc.sql("INSERT INTO email_outbox (attempt_id, participant_id, state, recipient, organization) "
                            + "VALUES (?, ?, 'HELD', ?, ?)")
                    .params(start.id(), start.participantId(), email.recipient(), email.organization())
                    .update();
            return null;
        });
    }

    /** Closes a start entry as void: not an attempt; the held e-mail is dropped (C8, M5). */
    public void closeVoid(UUID attemptId, UUID participantId, Instant at) {
        inTx(() -> {
            jdbc.sql("INSERT INTO attempt_end (attempt_id, participant_id, finished_at, void) VALUES (?, ?, ?, TRUE)")
                    .params(attemptId, participantId, ts(at)).update();
            dropMail(attemptId);
            return null;
        });
    }

    /**
     * Writes the end entry and releases or drops the e-mail in one transaction (AD-24). For COMPLETED or FORCED the
     * e-mail is queued with the given subject and body, or NO_ADDRESS without a recipient. A second completion for
     * the same participant fails on the unique index (DuplicateKeyException).
     */
    public void insertEnd(EndEntry end, String subject, String body) {
        inTx(() -> {
            insertEndRow(end, false);
            if (end.result() == Result.COMPLETED || end.result() == Result.FORCED) {
                int updated = jdbc.sql("UPDATE email_outbox SET state = 'QUEUED', subject = ?, body = ?, "
                                + "updated_at = now() WHERE attempt_id = ? AND state = 'HELD' AND recipient IS NOT NULL")
                        .params(subject, body, end.attemptId()).update();
                if (updated == 0) {
                    jdbc.sql("UPDATE email_outbox SET state = 'NO_ADDRESS', recipient = NULL, updated_at = now() "
                            + "WHERE attempt_id = ? AND state = 'HELD'").params(end.attemptId()).update();
                }
            } else {
                dropMail(end.attemptId());
            }
            return null;
        });
    }

    /** The held e-mail of an attempt, for the recovery job. */
    public Optional<HeldEmail> heldEmail(UUID attemptId) {
        return jdbc.sql("SELECT recipient, organization FROM email_outbox WHERE attempt_id = ? AND state = 'HELD'")
                .param(attemptId)
                .query((rs, n) -> new HeldEmail(rs.getString(1), rs.getString(2))).optional();
    }

    private void dropMail(UUID attemptId) {
        jdbc.sql("UPDATE email_outbox SET state = 'DROPPED', recipient = NULL, subject = NULL, body = NULL, "
                + "updated_at = now() WHERE attempt_id = ? AND state = 'HELD'").params(attemptId).update();
    }

    private void insertStartRow(StartEntry s) {
        jdbc.sql("INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks, proceeds, "
                        + "lock_owner, forced_request) VALUES (?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?::jsonb)")
                .params(s.id(), s.participantId(), s.requestedBy(), ts(s.requestedAt()), s.reason(),
                        Json.write(Json.checksToMaps(s.checks())), s.proceeds(), s.lockOwner(),
                        s.forcedRequest() == null ? null : Json.write(Json.forcedToMap(s.forcedRequest())))
                .update();
    }

    private void insertEndRow(EndEntry e, boolean isVoid) {
        jdbc.sql("INSERT INTO attempt_end (attempt_id, participant_id, finished_at, result, participant_status, "
                        + "revoked_credentials, failed_revocations, disabled_user_ids, failed_accounts, recovered, "
                        + "interruption_reason, void) VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?)")
                .params(e.attemptId(), e.participantId(), ts(e.finishedAt()), e.result().name(),
                        e.participantStatus().name(), e.revokedCredentials(), e.failedRevocations(),
                        Json.write(e.disabledUserIds().stream().map(UUID::toString).toList()), e.failedAccounts(),
                        e.recovered(), e.interruptionReason(), isVoid)
                .update();
    }

    /** A recorded attempt; a running one (start entry only) or a void one is not returned (AD-24, C18). */
    public Optional<Attempt> findAttempt(UUID participantId, UUID attemptId) {
        return jdbc.sql("SELECT " + ATTEMPT_COLUMNS + " FROM attempt_start s JOIN attempt_end e ON e.attempt_id = s.id "
                        + "LEFT JOIN email_outbox o ON o.attempt_id = s.id "
                        + "WHERE s.id = ? AND s.participant_id = ? AND e.void = FALSE")
                .params(attemptId, participantId)
                .query(OffboardingStore::mapAttempt).optional();
    }

    private static Attempt mapAttempt(ResultSet rs, int n) throws SQLException {
        UUID id = rs.getObject("id", UUID.class);
        UUID pid = rs.getObject("participant_id", UUID.class);
        StartEntry start = new StartEntry(id, pid, rs.getString("requested_by"), instant(rs, "requested_at"),
                rs.getString("reason"), Json.checksFrom(rs.getString("checks")), rs.getBoolean("proceeds"),
                rs.getObject("lock_owner", UUID.class), Json.forcedFrom(rs.getString("forced_request")));
        Result result = Result.valueOf(rs.getString("result"));
        EndEntry end = new EndEntry(id, pid, instant(rs, "finished_at"), result,
                ParticipantStatus.valueOf(rs.getString("participant_status")), rs.getInt("revoked_credentials"),
                rs.getInt("failed_revocations"), Json.uuidsFrom(rs.getString("disabled_user_ids")),
                rs.getInt("failed_accounts"), rs.getBoolean("recovered"), rs.getString("interruption_reason"));
        return new Attempt(start, end, notification(result, rs.getString("mail_state")));
    }

    static NotificationState notification(Result result, String mailState) {
        if ((result != Result.COMPLETED && result != Result.FORCED) || mailState == null) {
            return NotificationState.NOT_APPLICABLE;
        }
        return switch (mailState) {
            case "QUEUED", "HELD" -> NotificationState.QUEUED;
            case "SENT" -> NotificationState.SENT;
            case "NO_ADDRESS" -> NotificationState.NO_ADDRESS;
            default -> NotificationState.NOT_APPLICABLE;
        };
    }

    /** Notification state of one attempt now. */
    public NotificationState notificationOf(UUID attemptId, Result result) {
        String state = jdbc.sql("SELECT state FROM email_outbox WHERE attempt_id = ?").param(attemptId)
                .query(String.class).optional().orElse(null);
        return notification(result, state);
    }

    /**
     * Whether a repeat may skip the checks: a recorded attempt of this participant passed them (it has a start entry
     * that proceeds and was not closed as void), or a forced request was confirmed and ran (AD-04, m22).
     */
    public boolean hasPassedChecks(UUID participantId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM attempt_start s WHERE s.participant_id = ? AND s.proceeds "
                        + "AND NOT EXISTS (SELECT 1 FROM attempt_end e WHERE e.attempt_id = s.id AND e.void))")
                .param(participantId).query(Boolean.class).single();
    }

    /** The latest ended (not void) attempt of the participant. */
    public Optional<LatestAttempt> latestAttempt(UUID participantId) {
        return jdbc.sql("SELECT s.id, e.result, s.checks::text FROM attempt_start s JOIN attempt_end e "
                        + "ON e.attempt_id = s.id WHERE s.participant_id = ? AND e.void = FALSE "
                        + "ORDER BY s.requested_at DESC, e.finished_at DESC LIMIT 1")
                .param(participantId)
                .query((rs, n) -> new LatestAttempt(rs.getObject(1, UUID.class), Result.valueOf(rs.getString(2)),
                        Json.checksFrom(rs.getString(3))))
                .optional();
    }

    /** Start entries without end entry whose lock is no longer held by their owner (AD-24). */
    public List<OpenAttempt> openAttemptsWithoutLock(int limit) {
        return jdbc.sql("SELECT s.id, s.participant_id, s.forced_request IS NOT NULL, s.requested_at "
                        + "FROM attempt_start s WHERE NOT EXISTS (SELECT 1 FROM attempt_end e WHERE e.attempt_id = s.id) "
                        + "AND NOT EXISTS (SELECT 1 FROM participant_lock l WHERE l.participant_id = s.participant_id "
                        + "AND l.owner = s.lock_owner AND l.expires_at > now()) ORDER BY s.requested_at LIMIT ?")
                .param(limit)
                .query((rs, n) -> new OpenAttempt(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                        rs.getBoolean(3), instant(rs, "requested_at")))
                .list();
    }

    // ---------------------------------------------------------------- lock

    /** Takes the per-participant lock, or returns false when another live owner holds it (AD-16, C19). */
    public boolean tryLock(UUID participantId, UUID owner, Duration ttl) {
        return !jdbc.sql("INSERT INTO participant_lock (participant_id, owner, expires_at) "
                        + "VALUES (?, ?, now() + make_interval(secs => ?)) ON CONFLICT (participant_id) DO UPDATE "
                        + "SET owner = EXCLUDED.owner, expires_at = EXCLUDED.expires_at "
                        + "WHERE participant_lock.expires_at <= now() RETURNING owner")
                .params(participantId, owner, (double) ttl.toMillis() / 1000.0)
                .query(UUID.class).list().isEmpty();
    }

    /** Releases the lock only for its owner. */
    public void releaseLock(UUID participantId, UUID owner) {
        jdbc.sql("DELETE FROM participant_lock WHERE participant_id = ? AND owner = ?").params(participantId, owner)
                .update();
    }

    /** Whether a live lock is held for the participant (an attempt is running). */
    public boolean isLocked(UUID participantId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM participant_lock WHERE participant_id = ? AND expires_at > now())")
                .param(participantId).query(Boolean.class).single();
    }

    // ---------------------------------------------------------------- forced requests

    public void insertForced(ForcedRequest r) {
        jdbc.sql("INSERT INTO forced_request (id, participant_id, state, reason, based_on_offboarding_id, requested_by, "
                        + "requested_at, expires_at) VALUES (?, ?, 'PENDING', ?, ?, ?, ?, ?)")
                .params(r.id(), r.participantId(), r.reason(), r.basedOnOffboardingId(), r.requestedBy(),
                        ts(r.requestedAt()), ts(r.expiresAt()))
                .update();
    }

    public Optional<ForcedRequest> findForced(UUID participantId, UUID requestId) {
        return jdbc.sql("SELECT * FROM forced_request WHERE id = ? AND participant_id = ?")
                .params(requestId, participantId).query(OffboardingStore::mapForced).optional();
    }

    public boolean hasPendingForced(UUID participantId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM forced_request WHERE participant_id = ? AND state = 'PENDING' "
                + "AND expires_at > now())").param(participantId).query(Boolean.class).single();
    }

    public List<ForcedRequest> listForced(UUID participantId, Collection<ForcedRequestState> states, int limit) {
        expireDue();
        List<ForcedRequest> all = jdbc.sql("SELECT * FROM forced_request WHERE participant_id = ? "
                        + "ORDER BY requested_at DESC, id DESC")
                .param(participantId).query(OffboardingStore::mapForced).list();
        Instant now = Instant.now();
        return all.stream().filter(r -> states == null || states.isEmpty() || states.contains(r.effectiveState(now)))
                .limit(limit).toList();
    }

    /** PENDING to CANCELLED, only when still pending and not expired. */
    public boolean cancelForced(UUID requestId, String cancelledBy) {
        return jdbc.sql("UPDATE forced_request SET state = 'CANCELLED', cancelled_by = ? WHERE id = ? "
                + "AND state = 'PENDING' AND expires_at > now()").params(cancelledBy, requestId).update() == 1;
    }

    /** PENDING to CONFIRMED, only when still pending and not expired. */
    public boolean confirmForced(UUID requestId, String confirmedBy, UUID offboardingId) {
        return jdbc.sql("UPDATE forced_request SET state = 'CONFIRMED', confirmed_by = ?, offboarding_id = ? "
                        + "WHERE id = ? AND state = 'PENDING' AND expires_at > now()")
                .params(confirmedBy, offboardingId, requestId).update() == 1;
    }

    /** Sets PENDING requests past their expiry to EXPIRED (D112). */
    public int expireDue() {
        return jdbc.sql("UPDATE forced_request SET state = 'EXPIRED' WHERE state = 'PENDING' AND expires_at <= now()")
                .update();
    }

    private static ForcedRequest mapForced(ResultSet rs, int n) throws SQLException {
        return new ForcedRequest(rs.getObject("id", UUID.class), rs.getObject("participant_id", UUID.class),
                ForcedRequestState.valueOf(rs.getString("state")), rs.getString("reason"),
                rs.getObject("based_on_offboarding_id", UUID.class), rs.getString("requested_by"),
                instant(rs, "requested_at"), instant(rs, "expires_at"), rs.getString("confirmed_by"),
                rs.getObject("offboarding_id", UUID.class), rs.getString("cancelled_by"));
    }

    // ---------------------------------------------------------------- outbox

    public List<QueuedEmail> queuedEmails(int limit) {
        return jdbc.sql("SELECT attempt_id, participant_id, recipient, subject, body FROM email_outbox "
                        + "WHERE state = 'QUEUED' ORDER BY updated_at LIMIT ?")
                .param(limit)
                .query((rs, n) -> new QueuedEmail(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                        rs.getString(3), rs.getString(4), rs.getString(5)))
                .list();
    }

    /** SENT: recipient and body are deleted, the attempt id and the state are kept (m24). */
    public void markSent(UUID attemptId) {
        jdbc.sql("UPDATE email_outbox SET state = 'SENT', recipient = NULL, organization = NULL, subject = NULL, "
                + "body = NULL, updated_at = now() WHERE attempt_id = ? AND state = 'QUEUED'").param(attemptId).update();
    }

    /** Runs work under a transaction-scoped advisory lock, so one instance runs a job at a time (E110). */
    public boolean runExclusive(long key, Runnable work) {
        Boolean done = jobTx.execute(status -> {
            Boolean got = jdbc.sql("SELECT pg_try_advisory_xact_lock(?)").param(key).query(Boolean.class).single();
            if (!Boolean.TRUE.equals(got)) {
                return false;
            }
            work.run();
            return true;
        });
        return Boolean.TRUE.equals(done);
    }

    // ---------------------------------------------------------------- helpers

    private static Timestamp ts(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toInstant();
    }
}
