package eu.simpl.offboarding.store;

import eu.simpl.offboarding.support.Json;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

/** PostgreSQL access of the Offboarding service: attempt entries, lock, forced requests and the outbox. */
@Component
public class Store {
  public static final String HELD = "HELD";
  public static final String QUEUED = "QUEUED";
  public static final String SENT = "SENT";
  public static final String DROPPED = "DROPPED";

  /** The data of a start entry. */
  public record Start(UUID id, UUID participantId, String requestedBy, Instant requestedAt, String reason,
      String checksJson, String forcedJson, UUID lockOwner, String correlationId) {}

  /** The data of an end entry. */
  public record End(UUID attemptId, UUID participantId, Instant finishedAt, String result, String participantStatus,
      int revoked, int failedRevocations, List<String> disabledUserIds, int failedAccounts, boolean recovered,
      String interruptionReason) {}

  /** The e-mail held with a start entry. */
  public record Held(String recipient, String organization, String traceparent) {}

  /** A released e-mail ready to send. */
  public record Mail(UUID id, UUID attemptId, UUID participantId, String recipient, String subject, String body,
      UUID eventId, String correlationId, String traceparent) {}

  /** An attempt without an end entry. */
  public record Open(UUID id, UUID participantId, boolean forced, String organization, String recipient) {}

  private final JdbcTemplate jdbc;
  private final TransactionTemplate tx;

  public Store(JdbcTemplate jdbc, TransactionTemplate tx) {
    this.jdbc = jdbc;
    this.tx = tx;
  }

  private <T> T guard(Supplier<T> s) {
    try {
      return s.get();
    } catch (DuplicateKeyException e) {
      throw e;
    } catch (DataAccessException | org.springframework.transaction.TransactionException e) {
      throw new StoreUnavailable(e);
    }
  }

  public <T> T inTx(Supplier<T> s) {
    return guard(() -> tx.execute(status -> s.get()));
  }

  public boolean ping() {
    try {
      jdbc.queryForObject("SELECT 1", Integer.class);
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  // ---- lock (AD-16) ----
  public boolean tryLock(UUID participantId, UUID owner, Duration ttl) {
    return guard(() -> !jdbc.queryForList("INSERT INTO participant_lock (participant_id, owner, expires_at) "
        + "VALUES (?, ?, now() + ? * interval '1 millisecond') ON CONFLICT (participant_id) DO UPDATE "
        + "SET owner = EXCLUDED.owner, expires_at = EXCLUDED.expires_at WHERE participant_lock.expires_at <= now() "
        + "RETURNING owner", participantId, owner, ttl.toMillis()).isEmpty());
  }

  public void unlock(UUID participantId, UUID owner) {
    try {
      jdbc.update("DELETE FROM participant_lock WHERE participant_id = ? AND owner = ?", participantId, owner);
    } catch (RuntimeException e) {
      // the lock expires by itself (C19)
    }
  }

  public boolean locked(UUID participantId) {
    return guard(() -> !jdbc.queryForList("SELECT 1 FROM participant_lock WHERE participant_id = ? "
        + "AND expires_at > now()", participantId).isEmpty());
  }

  // ---- attempts (AD-12, AD-24) ----
  private void insertStartRow(Start s) {
    jdbc.update("INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks, "
        + "forced_request, lock_owner, correlation_id) VALUES (?,?,?,?,?,?::jsonb,?::jsonb,?,?)", s.id(),
        s.participantId(), s.requestedBy(), ts(s.requestedAt()), s.reason(), s.checksJson(), s.forcedJson(),
        s.lockOwner(), s.correlationId());
  }

  private void insertEndRow(End e) {
    jdbc.update("INSERT INTO attempt_end (attempt_id, participant_id, finished_at, result, participant_status, "
        + "revoked_credentials, failed_revocations, disabled_user_ids, failed_accounts, recovered, interruption_reason) "
        + "VALUES (?,?,?,?,?,?,?,?::jsonb,?,?,?)", e.attemptId(), e.participantId(), ts(e.finishedAt()), e.result(),
        e.participantStatus(), e.revoked(), e.failedRevocations(), Json.write(e.disabledUserIds()),
        e.failedAccounts(), e.recovered(), e.interruptionReason());
  }

  /** A STOPPED attempt is written in one go (with an optional extra step in the same transaction). */
  public void writeStopped(Start s, End e, Runnable alsoInTx) {
    inTx(() -> {
      insertStartRow(s);
      insertEndRow(e);
      if (alsoInTx != null) {
        alsoInTx.run();
      }
      return null;
    });
  }

  /** The start entry with the held outbox entry, before any change (AD-24). */
  public void writeStart(Start s, Held held, UUID eventId, Runnable alsoInTx) {
    inTx(() -> {
      insertStartRow(s);
      if (held != null) {
        jdbc.update("INSERT INTO outbox (id, attempt_id, participant_id, state, recipient, organization, event_id, "
            + "correlation_id, traceparent) VALUES (?,?,?,?,?,?,?,?,?)", UUID.randomUUID(), s.id(),
            s.participantId(), HELD, held.recipient(), held.organization(), eventId, s.correlationId(),
            held.traceparent());
      }
      if (alsoInTx != null) {
        alsoInTx.run();
      }
      return null;
    });
  }

  public void writeVoid(UUID attemptId, UUID participantId, Instant at, Runnable alsoInTx) {
    inTx(() -> {
      insertEndRow(new End(attemptId, participantId, at, "VOID", null, 0, 0, List.of(), 0, false, null));
      jdbc.update("UPDATE outbox SET state = ?, recipient = NULL, organization = NULL WHERE attempt_id = ?",
          DROPPED, attemptId);
      if (alsoInTx != null) {
        alsoInTx.run();
      }
      return null;
    });
  }

  /**
   * The end entry and the release (or drop) of the outbox entry in one transaction. Returns false when another
   * attempt already recorded COMPLETED or FORCED for the participant (A39).
   */
  public boolean writeEnd(End e, String subject, String body) {
    try {
      inTx(() -> {
        insertEndRow(e);
        boolean completed = "COMPLETED".equals(e.result()) || "FORCED".equals(e.result());
        if (completed) {
          jdbc.update("UPDATE outbox SET state = ?, subject = ?, body = ?, released_at = now() "
              + "WHERE attempt_id = ? AND state = ?", QUEUED, subject, body, e.attemptId(), HELD);
        } else {
          dropOutbox(e.attemptId());
        }
        return null;
      });
      return true;
    } catch (DuplicateKeyException dup) {
      return false;
    }
  }

  private void dropOutbox(UUID attemptId) {
    jdbc.update("UPDATE outbox SET state = ?, recipient = NULL, organization = NULL, subject = NULL, body = NULL "
        + "WHERE attempt_id = ? AND state = ?", DROPPED, attemptId, HELD);
  }

  public Optional<AttemptRow> find(UUID participantId, UUID attemptId) {
    return guard(() -> jdbc.query(SELECT_ATTEMPT + " WHERE s.id = ? AND s.participant_id = ? AND e.result <> 'VOID'",
        this::attemptRow, attemptId, participantId).stream().findFirst());
  }

  /** The latest ended attempt of the participant (F2). */
  public Optional<AttemptRow> latest(UUID participantId) {
    return guard(() -> jdbc.query(SELECT_ATTEMPT + " WHERE s.participant_id = ? AND e.result <> 'VOID' "
        + "ORDER BY s.seq DESC LIMIT 1", this::attemptRow, participantId).stream().findFirst());
  }

  /** AD-04, m22: an attempt of P whose checks all passed, or a forced attempt, exists (not void). */
  public boolean hasProof(UUID participantId) {
    return guard(() -> !jdbc.queryForList("SELECT 1 FROM attempt_start s LEFT JOIN attempt_end e ON e.attempt_id = s.id "
        + "WHERE s.participant_id = ? AND (e.result IS NULL OR e.result NOT IN ('VOID','STOPPED')) "
        + "AND (s.forced_request IS NOT NULL OR NOT jsonb_path_exists(s.checks, "
        + "'$[*] ? (@.outcome != \"PASSED\" && @.outcome != \"NOT_APPLICABLE\")')) LIMIT 1", participantId).isEmpty());
  }

  /** Attempts without an end entry whose lock has expired and whose call deadline has surely passed. */
  public List<Open> openAttempts(Duration minAge) {
    return guard(() -> jdbc.query("SELECT s.id, s.participant_id, s.forced_request IS NOT NULL AS forced, "
        + "o.organization, o.recipient FROM attempt_start s LEFT JOIN attempt_end e ON e.attempt_id = s.id "
        + "LEFT JOIN outbox o ON o.attempt_id = s.id WHERE e.attempt_id IS NULL "
        + "AND s.created_at < now() - ? * interval '1 millisecond' AND NOT EXISTS (SELECT 1 FROM participant_lock l "
        + "WHERE l.participant_id = s.participant_id AND l.owner = s.lock_owner AND l.expires_at > now()) "
        + "ORDER BY s.seq LIMIT 50", (rs, i) -> new Open(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
        rs.getBoolean(3), rs.getString(4), rs.getString(5)), minAge.toMillis()));
  }

  public void recoverEnd(End e, String subject, String body) {
    if (!writeEnd(e, subject, body)) {
      writeEnd(new End(e.attemptId(), e.participantId(), e.finishedAt(), "INTERRUPTED", "OFFBOARDED", 0, 0,
          List.of(), 0, true, "ANOTHER_ATTEMPT_COMPLETED"), null, null);
    }
  }

  private static final String SELECT_ATTEMPT = "SELECT s.id, s.participant_id, s.requested_by, s.requested_at, "
      + "s.reason, s.checks::text, s.forced_request::text, e.finished_at, e.result, e.participant_status, "
      + "e.revoked_credentials, e.failed_revocations, e.disabled_user_ids::text, e.failed_accounts, e.recovered, "
      + "e.interruption_reason, o.state FROM attempt_start s JOIN attempt_end e ON e.attempt_id = s.id "
      + "LEFT JOIN outbox o ON o.attempt_id = s.id";

  private AttemptRow attemptRow(ResultSet rs, int i) throws SQLException {
    List<String> ids = new ArrayList<>();
    for (JsonNode n : Json.parse(rs.getString(13))) {
      ids.add(n.asString());
    }
    String forced = rs.getString(7);
    return new AttemptRow(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3),
        rs.getTimestamp(4).toInstant(), rs.getString(5), Json.parse(rs.getString(6)),
        forced == null ? null : Json.parse(forced), rs.getTimestamp(8).toInstant(), rs.getString(9),
        rs.getString(10), rs.getInt(11), rs.getInt(12), ids, rs.getInt(14), rs.getBoolean(15), rs.getString(16),
        rs.getString(17));
  }

  // ---- forced requests (AD-20) ----
  public record Forced(UUID id, UUID participantId, String state, String reason, UUID basedOn, String requestedBy,
      Instant requestedAt, Instant expiresAt, String confirmedBy, UUID offboardingId, String cancelledBy) {}

  private static final String SELECT_FORCED = "SELECT id, participant_id, state, reason, based_on_offboarding_id, "
      + "requested_by, requested_at, expires_at, confirmed_by, offboarding_id, cancelled_by FROM forced_request";

  private Forced forcedRow(ResultSet rs, int i) throws SQLException {
    return new Forced(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3), rs.getString(4),
        rs.getObject(5, UUID.class), rs.getString(6), rs.getTimestamp(7).toInstant(),
        rs.getTimestamp(8).toInstant(), rs.getString(9), rs.getObject(10, UUID.class), rs.getString(11));
  }

  public List<Forced> forcedOf(UUID participantId) {
    return guard(() -> jdbc.query(SELECT_FORCED + " WHERE participant_id = ? ORDER BY seq DESC LIMIT 100",
        this::forcedRow, participantId));
  }

  public Optional<Forced> forced(UUID participantId, UUID requestId) {
    return guard(() -> jdbc.query(SELECT_FORCED + " WHERE id = ? AND participant_id = ?", this::forcedRow, requestId,
        participantId).stream().findFirst());
  }

  /** Inserts a PENDING request after expiring the participant's lapsed ones; false when one is still pending. */
  public boolean insertForced(Forced f, Instant now) {
    try {
      return inTx(() -> {
        jdbc.update("UPDATE forced_request SET state = 'EXPIRED' WHERE participant_id = ? AND state = 'PENDING' "
            + "AND expires_at <= ?", f.participantId(), ts(now));
        jdbc.update("INSERT INTO forced_request (id, participant_id, state, reason, based_on_offboarding_id, "
            + "requested_by, requested_at, expires_at) VALUES (?,?,?,?,?,?,?,?)", f.id(), f.participantId(), "PENDING",
            f.reason(), f.basedOn(), f.requestedBy(), ts(f.requestedAt()), ts(f.expiresAt()));
        return true;
      });
    } catch (DuplicateKeyException e) {
      return false;
    }
  }

  /** Moves a request out of PENDING; false when it was no longer pending (or had expired). */
  public boolean transition(UUID requestId, String to, String by, UUID offboardingId, Instant now) {
    String column = "CONFIRMED".equals(to) ? "confirmed_by" : "cancelled_by";
    return guard(() -> jdbc.update("UPDATE forced_request SET state = ?, " + column + " = ?, offboarding_id = ? "
        + "WHERE id = ? AND state = 'PENDING' AND expires_at > ?", to, by, offboardingId, requestId, ts(now)) == 1);
  }

  public void reopen(UUID requestId) {
    jdbc.update("UPDATE forced_request SET state = 'PENDING', confirmed_by = NULL, offboarding_id = NULL "
        + "WHERE id = ? AND state = 'CONFIRMED'", requestId);
  }

  public int expireDue(Instant now) {
    return guard(() -> jdbc.update("UPDATE forced_request SET state = 'EXPIRED' WHERE state = 'PENDING' "
        + "AND expires_at <= ?", ts(now)));
  }

  // ---- outbox relay ----
  public List<Mail> claimQueued(int limit) {
    return jdbc.query("SELECT id, attempt_id, participant_id, recipient, subject, body, event_id, correlation_id, "
        + "traceparent FROM outbox WHERE state = 'QUEUED' ORDER BY released_at LIMIT ? FOR UPDATE SKIP LOCKED",
        (rs, i) -> new Mail(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getObject(3, UUID.class),
            rs.getString(4), rs.getString(5), rs.getString(6), rs.getObject(7, UUID.class), rs.getString(8),
            rs.getString(9)), limit);
  }

  public void markSent(UUID id) {
    jdbc.update("UPDATE outbox SET state = 'SENT', sent_at = now(), recipient = NULL, organization = NULL, "
        + "subject = NULL, body = NULL WHERE id = ?", id);
  }

  /** Runs body under a transaction-scoped advisory lock (D140); false when another instance holds it. */
  public boolean underJobLock(long key, Runnable body) {
    return Boolean.TRUE.equals(tx.execute(status -> {
      Boolean got = jdbc.queryForObject("SELECT pg_try_advisory_xact_lock(?)", Boolean.class, key);
      if (!Boolean.TRUE.equals(got)) {
        return false;
      }
      body.run();
      return true;
    }));
  }

  private static Timestamp ts(Instant i) {
    return Timestamp.from(i);
  }
}
