package eu.europa.ec.simpl.offboarding.store;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** JdbcTemplate implementation of the store. The attempt tables allow INSERT and SELECT only. */
@Repository
public class JdbcOffboardingStore implements OffboardingStore {

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public JdbcOffboardingStore(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Override
    public void insertStart(AttemptStartRow row) {
        jdbc.update(
                "INSERT INTO attempt_start (attempt_id, participant_id, requested_by, requested_at, reason, checks, forced_request) "
                        + "VALUES (?, ?, ?, ?, ?, ?::jsonb, ?::jsonb)",
                row.attemptId(),
                row.participantId(),
                row.requestedBy(),
                toSql(row.requestedAt()),
                row.reason(),
                toJson(row.checks()),
                row.forcedRequest() == null ? null : toJson(row.forcedRequest()));
    }

    @Override
    public void insertEnd(AttemptEndRow row) {
        jdbc.update(
                "INSERT INTO attempt_end (attempt_id, participant_id, result, participant_status, finished_at, "
                        + "revoked_credentials, failed_revocations, disabled_accounts, disabled_user_ids, failed_accounts, "
                        + "recovered, interruption_reason, voided) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?)",
                row.attemptId(),
                row.participantId(),
                row.result().name(),
                row.participantStatus().name(),
                toSql(row.finishedAt()),
                row.revokedCredentials(),
                row.failedRevocations(),
                row.disabledAccounts(),
                toJson(row.disabledUserIds()),
                row.failedAccounts(),
                row.recovered(),
                row.interruptionReason(),
                row.voided());
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void writeStopped(AttemptStartRow start, AttemptEndRow end) {
        insertStart(start);
        insertEnd(end);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void writeStartAndOutbox(AttemptStartRow start, OutboxRow outbox) {
        insertStart(start);
        if (outbox != null) {
            insertOutbox(outbox);
        }
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void writeEndAndRelease(AttemptEndRow end, UUID attemptId, String subject, String body, boolean release) {
        insertEnd(end);
        if (release) {
            releaseOutbox(attemptId, subject, body);
        } else {
            deleteOutbox(attemptId);
        }
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void voidStart(AttemptEndRow voidEnd) {
        insertEnd(voidEnd);
        deleteOutbox(voidEnd.attemptId());
    }

    @Override
    public Optional<AttemptStartRow> findStart(UUID attemptId) {
        List<AttemptStartRow> rows = jdbc.query(
                "SELECT attempt_id, participant_id, requested_by, requested_at, reason, checks::text, forced_request::text "
                        + "FROM attempt_start WHERE attempt_id = ?",
                new AttemptStartMapper(),
                attemptId);
        return rows.stream().findFirst();
    }

    @Override
    public Optional<AttemptEndRow> findEnd(UUID attemptId) {
        List<AttemptEndRow> rows = jdbc.query(
                "SELECT attempt_id, participant_id, result, participant_status, finished_at, revoked_credentials, "
                        + "failed_revocations, disabled_accounts, disabled_user_ids::text, failed_accounts, recovered, "
                        + "interruption_reason, voided FROM attempt_end WHERE attempt_id = ?",
                new AttemptEndMapper(),
                attemptId);
        return rows.stream().findFirst();
    }

    @Override
    public Optional<AttemptEndRow> findLatestEnd(UUID participantId) {
        List<AttemptEndRow> rows = jdbc.query(
                "SELECT attempt_id, participant_id, result, participant_status, finished_at, revoked_credentials, "
                        + "failed_revocations, disabled_accounts, disabled_user_ids::text, failed_accounts, recovered, "
                        + "interruption_reason, voided FROM attempt_end WHERE participant_id = ? AND voided = false "
                        + "ORDER BY finished_at DESC LIMIT 1",
                new AttemptEndMapper(),
                participantId);
        return rows.stream().findFirst();
    }

    @Override
    public List<AttemptStartRow> findOpenStarts(int offset, int limit) {
        return jdbc.query(
                "SELECT s.attempt_id, s.participant_id, s.requested_by, s.requested_at, s.reason, s.checks::text, "
                        + "s.forced_request::text FROM attempt_start s WHERE NOT EXISTS "
                        + "(SELECT 1 FROM attempt_end e WHERE e.attempt_id = s.attempt_id) "
                        + "ORDER BY s.requested_at ASC OFFSET ? LIMIT ?",
                new AttemptStartMapper(),
                offset,
                limit);
    }

    @Override
    public boolean hasCompletedOrForcedEnd(UUID participantId) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM attempt_end WHERE participant_id = ? AND result IN ('COMPLETED','FORCED')",
                Integer.class,
                participantId);
        return count != null && count > 0;
    }

    @Override
    public boolean hasPassedAttempt(UUID participantId) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM attempt_end WHERE participant_id = ? AND voided = false "
                        + "AND result IN ('COMPLETED','FORCED','INTERRUPTED')",
                Integer.class,
                participantId);
        return count != null && count > 0;
    }

    @Override
    public boolean hasConfirmedForcedRequest(UUID participantId) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM forced_request WHERE participant_id = ? AND state = 'CONFIRMED'",
                Integer.class,
                participantId);
        return count != null && count > 0;
    }

    @Override
    public void insertForcedRequest(ForcedRequestRow row) {
        jdbc.update(
                "INSERT INTO forced_request (id, participant_id, state, reason, based_on_offboarding_id, requested_by, "
                        + "requested_at, expires_at, confirmed_by, offboarding_id, cancelled_by) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                row.id(),
                row.participantId(),
                row.state().name(),
                row.reason(),
                row.basedOnOffboardingId(),
                row.requestedBy(),
                toSql(row.requestedAt()),
                toSql(row.expiresAt()),
                row.confirmedBy(),
                row.offboardingId(),
                row.cancelledBy());
    }

    @Override
    public Optional<ForcedRequestRow> findForcedRequest(UUID id) {
        List<ForcedRequestRow> rows =
                jdbc.query("SELECT * FROM forced_request WHERE id = ?", new ForcedRequestMapper(), id);
        return rows.stream().findFirst();
    }

    @Override
    public List<ForcedRequestRow> findForcedRequestsByParticipant(UUID participantId) {
        return jdbc.query(
                "SELECT * FROM forced_request WHERE participant_id = ? ORDER BY requested_at DESC",
                new ForcedRequestMapper(),
                participantId);
    }

    @Override
    public Optional<ForcedRequestRow> findPendingForcedRequest(UUID participantId) {
        List<ForcedRequestRow> rows = jdbc.query(
                "SELECT * FROM forced_request WHERE participant_id = ? AND state = 'PENDING'",
                new ForcedRequestMapper(),
                participantId);
        return rows.stream().findFirst();
    }

    @Override
    public void markForcedRequestConfirmed(UUID id, String confirmedBy, UUID offboardingId) {
        jdbc.update(
                "UPDATE forced_request SET state = 'CONFIRMED', confirmed_by = ?, offboarding_id = ? WHERE id = ?",
                confirmedBy,
                offboardingId,
                id);
    }

    @Override
    public void markForcedRequestCancelled(UUID id, String cancelledBy) {
        jdbc.update("UPDATE forced_request SET state = 'CANCELLED', cancelled_by = ? WHERE id = ?", cancelledBy, id);
    }

    @Override
    public List<UUID> expireForcedRequests(Instant now) {
        return jdbc.queryForList(
                "UPDATE forced_request SET state = 'EXPIRED' WHERE state = 'PENDING' AND expires_at < ? RETURNING id",
                UUID.class,
                toSql(now));
    }

    @Override
    public void insertOutbox(OutboxRow row) {
        jdbc.update(
                "INSERT INTO outbox (attempt_id, participant_id, state, recipient, subject, body, event_id) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                row.attemptId(),
                row.participantId(),
                row.state(),
                row.recipient(),
                row.subject(),
                row.body(),
                row.eventId());
    }

    @Override
    public Optional<OutboxRow> findOutbox(UUID attemptId) {
        List<OutboxRow> rows = jdbc.query(
                "SELECT attempt_id, participant_id, state, recipient, subject, body, event_id FROM outbox WHERE attempt_id = ?",
                new OutboxMapper(),
                attemptId);
        return rows.stream().findFirst();
    }

    @Override
    public void releaseOutbox(UUID attemptId, String subject, String body) {
        jdbc.update(
                "UPDATE outbox SET state = 'QUEUED', subject = ?, body = ? WHERE attempt_id = ? AND state = 'HELD'",
                subject,
                body,
                attemptId);
    }

    @Override
    public void markOutboxSent(UUID attemptId) {
        jdbc.update(
                "UPDATE outbox SET state = 'SENT', recipient = NULL, subject = NULL, body = NULL WHERE attempt_id = ?",
                attemptId);
    }

    @Override
    public void deleteOutbox(UUID attemptId) {
        jdbc.update("DELETE FROM outbox WHERE attempt_id = ?", attemptId);
    }

    @Override
    public List<OutboxRow> findQueuedOutbox(int offset, int limit) {
        return jdbc.query(
                "SELECT attempt_id, participant_id, state, recipient, subject, body, event_id FROM outbox "
                        + "WHERE state = 'QUEUED' ORDER BY attempt_id ASC OFFSET ? LIMIT ?",
                new OutboxMapper(),
                offset,
                limit);
    }

    @Override
    public boolean acquireLock(UUID participantId, String owner, Instant lockUntil, Instant now) {
        String sql = "INSERT INTO participant_lock (participant_id, owner, lock_until) VALUES (?, ?, ?) "
                + "ON CONFLICT (participant_id) DO UPDATE SET owner = EXCLUDED.owner, lock_until = EXCLUDED.lock_until "
                + "WHERE participant_lock.lock_until < ? RETURNING participant_id";
        try {
            jdbc.queryForObject(sql, UUID.class, participantId, owner, toSql(lockUntil), toSql(now));
            return true;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public void releaseLock(UUID participantId, String owner) {
        jdbc.update("DELETE FROM participant_lock WHERE participant_id = ? AND owner = ?", participantId, owner);
    }

    @Override
    public boolean isLockHeld(UUID participantId, Instant now) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM participant_lock WHERE participant_id = ? AND lock_until >= ?",
                Integer.class,
                participantId,
                toSql(now));
        return count != null && count > 0;
    }

    private java.sql.Timestamp toSql(Instant instant) {
        return java.sql.Timestamp.from(instant);
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialise store value", e);
        }
    }

    private <T> T fromJson(String json, TypeReference<T> type) {
        if (json == null) {
            return null;
        }
        try {
            return mapper.readValue(json, type);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialise store value", e);
        }
    }

    private Instant fromSql(java.sql.Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }

    private class AttemptStartMapper implements RowMapper<AttemptStartRow> {
        @Override
        public AttemptStartRow mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new AttemptStartRow(
                    (UUID) rs.getObject("attempt_id"),
                    (UUID) rs.getObject("participant_id"),
                    rs.getString("requested_by"),
                    fromSql(rs.getTimestamp("requested_at")),
                    rs.getString("reason"),
                    fromJson(rs.getString("checks"), new TypeReference<List<CheckResult>>() {}),
                    fromJson(rs.getString("forced_request"), new TypeReference<ForcedRequestSummary>() {}));
        }
    }

    private class AttemptEndMapper implements RowMapper<AttemptEndRow> {
        @Override
        public AttemptEndRow mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new AttemptEndRow(
                    (UUID) rs.getObject("attempt_id"),
                    (UUID) rs.getObject("participant_id"),
                    OffboardingResult.valueOf(rs.getString("result")),
                    ParticipantStatus.valueOf(rs.getString("participant_status")),
                    fromSql(rs.getTimestamp("finished_at")),
                    rs.getInt("revoked_credentials"),
                    rs.getInt("failed_revocations"),
                    rs.getInt("disabled_accounts"),
                    fromJson(rs.getString("disabled_user_ids"), new TypeReference<List<UUID>>() {}),
                    rs.getInt("failed_accounts"),
                    rs.getBoolean("recovered"),
                    rs.getString("interruption_reason"),
                    rs.getBoolean("voided"));
        }
    }

    private class ForcedRequestMapper implements RowMapper<ForcedRequestRow> {
        @Override
        public ForcedRequestRow mapRow(ResultSet rs, int rowNum) throws SQLException {
            String confirmedBy = rs.getString("confirmed_by");
            String cancelledBy = rs.getString("cancelled_by");
            return new ForcedRequestRow(
                    (UUID) rs.getObject("id"),
                    (UUID) rs.getObject("participant_id"),
                    ForcedRequestState.valueOf(rs.getString("state")),
                    rs.getString("reason"),
                    (UUID) rs.getObject("based_on_offboarding_id"),
                    rs.getString("requested_by"),
                    fromSql(rs.getTimestamp("requested_at")),
                    fromSql(rs.getTimestamp("expires_at")),
                    confirmedBy,
                    (UUID) rs.getObject("offboarding_id"),
                    cancelledBy);
        }
    }

    private class OutboxMapper implements RowMapper<OutboxRow> {
        @Override
        public OutboxRow mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new OutboxRow(
                    (UUID) rs.getObject("attempt_id"),
                    (UUID) rs.getObject("participant_id"),
                    rs.getString("state"),
                    rs.getString("recipient"),
                    rs.getString("subject"),
                    rs.getString("body"),
                    (UUID) rs.getObject("event_id"));
        }
    }
}
