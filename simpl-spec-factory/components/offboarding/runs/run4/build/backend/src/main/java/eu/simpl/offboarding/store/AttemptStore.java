package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.Types.Check;
import eu.simpl.offboarding.domain.Types.NotificationState;
import eu.simpl.offboarding.domain.Types.Outcome;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.Result;
import eu.simpl.offboarding.observability.Json;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;

/**
 * Attempt entries (AD-24, M5): a start entry written before any change and an end entry written when the
 * attempt ends; both insert-only. The application role cannot update or delete them (m27).
 */
@Repository
public class AttemptStore {

    private final JdbcClient jdbc;

    public AttemptStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** What the start entry holds. */
    public record Start(UUID id, UUID participantId, String requestedBy, Instant requestedAt, String reason,
                        List<CheckOutcome> checks, boolean checksPassed, AttemptRecord.ForcedSummary forced, String correlationId) {
    }

    /** What the end entry holds. */
    public record End(UUID offboardingId, UUID participantId, Result result, ParticipantStatus participantStatus,
                      Instant finishedAt, int revoked, int failedRevocations, List<String> disabledUserIds,
                      int failedAccounts, boolean recovered, String interruptionReason) {
    }

    public void insertStart(Start s) {
        jdbc.sql("""
                INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks, checks_passed,
                  forced_request_id, forced_requested_by, forced_confirmed_by, forced_reason, correlation_id)
                VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?, ?)""")
                .params(s.id(), s.participantId(), s.requestedBy(), ts(s.requestedAt()), s.reason(), checksJson(s.checks()),
                        s.checksPassed(), s.forced() == null ? null : s.forced().id(),
                        s.forced() == null ? null : s.forced().requestedBy(), s.forced() == null ? null : s.forced().confirmedBy(),
                        s.forced() == null ? null : s.forced().reason(), s.correlationId())
                .update();
    }

    public void insertEnd(End e) {
        jdbc.sql("""
                INSERT INTO attempt_end (offboarding_id, participant_id, void, result, participant_status, finished_at,
                  revoked_credentials, failed_revocations, disabled_accounts, disabled_user_ids, failed_accounts, recovered,
                  interruption_reason)
                VALUES (?, ?, false, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?)""")
                .params(e.offboardingId(), e.participantId(), e.result().name(), e.participantStatus().name(), ts(e.finishedAt()),
                        e.revoked(), e.failedRevocations(), e.disabledUserIds().size(), Json.write(e.disabledUserIds()),
                        e.failedAccounts(), e.recovered(), e.interruptionReason())
                .update();
    }

    /** Closes a start entry as void: not an attempt, never returned (AD-24). */
    public void insertVoid(UUID offboardingId, UUID participantId, Instant at) {
        jdbc.sql("INSERT INTO attempt_end (offboarding_id, participant_id, void, finished_at) VALUES (?, ?, true, ?)")
                .params(offboardingId, participantId, ts(at)).update();
    }

    private static final String SELECT = """
            SELECT s.id, s.participant_id, s.requested_by, s.requested_at, s.reason, s.checks, s.forced_request_id,
                   s.forced_requested_by, s.forced_confirmed_by, s.forced_reason, e.result, e.participant_status,
                   e.finished_at, e.revoked_credentials, e.failed_revocations, e.disabled_user_ids, e.failed_accounts,
                   e.recovered, e.interruption_reason, o.state AS outbox_state
              FROM attempt_start s JOIN attempt_end e ON e.offboarding_id = s.id AND NOT e.void
              LEFT JOIN outbox o ON o.offboarding_id = s.id
            """;

    /** The ended attempt with this id for this participant (C18, AD-24: a running attempt is not returned). */
    public Optional<AttemptRecord> find(UUID participantId, UUID offboardingId) {
        return jdbc.sql(SELECT + " WHERE s.id = ? AND s.participant_id = ?")
                .params(offboardingId, participantId).query(AttemptStore::map).optional();
    }

    /** The latest ended attempt of the participant. */
    public Optional<AttemptRecord> latestEnded(UUID participantId) {
        return jdbc.sql(SELECT + " WHERE s.participant_id = ? ORDER BY s.requested_at DESC, e.finished_at DESC LIMIT 1")
                .params(participantId).query(AttemptStore::map).optional();
    }

    /** True when an attempt of the participant passed its checks or a forced request was confirmed (AD-04, m22). */
    public boolean checksPassedBefore(UUID participantId) {
        Integer n = jdbc.sql("""
                SELECT count(*) FROM attempt_start s LEFT JOIN attempt_end e ON e.offboarding_id = s.id
                 WHERE s.participant_id = ? AND s.checks_passed AND (e.offboarding_id IS NULL OR NOT e.void)""")
                .params(participantId).query(Integer.class).single();
        return n != null && n > 0;
    }

    /** An open attempt (start entry without end entry). */
    public record Open(UUID id, UUID participantId, boolean forced) {
    }

    /** Start entries without an end entry, older than the lock expiry (AD-24 recovery). */
    public List<Open> openOlderThan(java.time.Duration lockTtl, int limit) {
        return jdbc.sql("""
                SELECT s.id, s.participant_id, s.forced_request_id IS NOT NULL AS forced FROM attempt_start s
                 WHERE NOT EXISTS (SELECT 1 FROM attempt_end e WHERE e.offboarding_id = s.id)
                   AND s.started_at_system < now() - make_interval(secs => ?)
                 ORDER BY s.started_at_system LIMIT ?""")
                .params(lockTtl.toSeconds(), limit)
                .query((rs, i) -> new Open(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getBoolean(3)))
                .list();
    }

    static AttemptRecord map(ResultSet rs, int row) throws SQLException {
        UUID forcedId = rs.getObject("forced_request_id", UUID.class);
        AttemptRecord.ForcedSummary forced = forcedId == null ? null : new AttemptRecord.ForcedSummary(forcedId,
                rs.getString("forced_requested_by"), rs.getString("forced_confirmed_by"), rs.getString("forced_reason"));
        Result result = Result.valueOf(rs.getString("result"));
        List<String> userIds = new ArrayList<>();
        JsonNode ids = Json.parse(rs.getString("disabled_user_ids"));
        if (ids != null) {
            ids.forEach(id -> userIds.add(id.asString()));
        }
        return new AttemptRecord(rs.getObject("id", UUID.class), rs.getObject("participant_id", UUID.class),
                ParticipantStatus.valueOf(rs.getString("participant_status")), rs.getString("requested_by"),
                rs.getTimestamp("requested_at").toInstant(), rs.getTimestamp("finished_at").toInstant(), rs.getString("reason"),
                result, parseChecks(rs.getString("checks")), rs.getInt("revoked_credentials"), rs.getInt("failed_revocations"),
                userIds, rs.getInt("failed_accounts"), notification(result, rs.getString("outbox_state")),
                rs.getBoolean("recovered"), forced, rs.getString("interruption_reason"));
    }

    /** notification from the outbox entry (S4); NOT_APPLICABLE unless the attempt completed. */
    static NotificationState notification(Result result, String outboxState) {
        if (result != Result.COMPLETED && result != Result.FORCED) {
            return NotificationState.NOT_APPLICABLE;
        }
        if (outboxState == null) {
            return NotificationState.NO_ADDRESS;
        }
        return switch (outboxState) {
            case "SENT" -> NotificationState.SENT;
            case "QUEUED" -> NotificationState.QUEUED;
            case "NO_ADDRESS" -> NotificationState.NO_ADDRESS;
            default -> NotificationState.NOT_APPLICABLE;
        };
    }

    static String checksJson(List<CheckOutcome> checks) {
        return Json.write(checks.stream().map(AttemptRecord::checkJson).toList());
    }

    static List<CheckOutcome> parseChecks(String json) {
        List<CheckOutcome> checks = new ArrayList<>();
        JsonNode node = Json.parse(json);
        if (node != null) {
            for (JsonNode c : node) {
                JsonNode count = c.get("activeCount");
                checks.add(new CheckOutcome(Check.valueOf(c.path("check").asString()), Outcome.valueOf(c.path("outcome").asString()),
                        count == null ? null : count.asInt()));
            }
        }
        return checks;
    }

    static Timestamp ts(Instant instant) {
        return Timestamp.from(instant);
    }

    static Map<String, Object> unused() {
        return Map.of();
    }
}
