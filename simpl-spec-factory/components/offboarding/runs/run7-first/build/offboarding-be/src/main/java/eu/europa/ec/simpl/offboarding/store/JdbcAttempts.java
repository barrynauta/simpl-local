package eu.europa.ec.simpl.offboarding.store;

import static eu.europa.ec.simpl.offboarding.store.Sql.JSON;
import static eu.europa.ec.simpl.offboarding.store.Sql.instant;
import static eu.europa.ec.simpl.offboarding.store.Sql.ts;
import static eu.europa.ec.simpl.offboarding.store.Sql.uuid;

import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.Enums.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.service.AttemptRecorder;
import eu.europa.ec.simpl.offboarding.service.Stores;
import eu.europa.ec.simpl.offboarding.service.Stores.EndEntry;
import eu.europa.ec.simpl.offboarding.service.Stores.EndWrite;
import eu.europa.ec.simpl.offboarding.service.Stores.HeldEmail;
import eu.europa.ec.simpl.offboarding.service.Stores.OpenAttempt;
import eu.europa.ec.simpl.offboarding.service.Stores.StartEntry;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;

/** Attempt entries in PostgreSQL: insert and select only (m27). */
public class JdbcAttempts implements Stores.Attempts {
    private static final String RECORD_SELECT =
            """
            select s.*, e.result, e.finished_at, e.participant_status, e.revoked_credentials, e.failed_revocations,
                   e.disabled_accounts, e.disabled_user_ids, e.failed_accounts, e.recovered, e.interruption_reason,
                   o.state as outbox_state
              from attempt_start s
              join attempt_end e on e.attempt_id = s.id
              left join email_outbox o on o.attempt_id = s.id
            """;

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;

    public JdbcAttempts(JdbcClient jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    @Override
    public void writeStopped(StartEntry start, EndEntry end) {
        tx.executeWithoutResult(status -> {
            insertStart(start);
            insertEnd(end);
        });
    }

    @Override
    public void writeStart(StartEntry start, HeldEmail email) {
        tx.executeWithoutResult(status -> {
            insertStart(start);
            jdbc.sql(
                            """
                    insert into email_outbox (attempt_id, participant_id, event_id, state, recipient, organization,
                                              correlation_id)
                    values (:id, :pid, :event, 'HELD', :recipient, :org, :corr)
                    """)
                    .param("id", start.id())
                    .param("pid", start.participantId())
                    .param("event", UUID.randomUUID())
                    .param("recipient", email == null ? null : email.recipient())
                    .param("org", email == null ? null : truncate(email.organization()))
                    .param("corr", start.correlationId())
                    .update();
        });
    }

    @Override
    public EndWrite writeEnd(EndEntry end, EmailRenderer.Email email) {
        try {
            tx.executeWithoutResult(status -> {
                insertEnd(end);
                releaseEmail(end, email);
            });
            return EndWrite.WRITTEN;
        } catch (DuplicateKeyException e) {
            if (isCompletion(end.result())) {
                return EndWrite.ANOTHER_ATTEMPT_COMPLETED;
            }
            throw e;
        }
    }

    private void releaseEmail(EndEntry end, EmailRenderer.Email email) {
        String state;
        if (!isCompletion(end.result())) {
            state = "VOID";
        } else {
            state = email == null ? "NO_ADDRESS" : "QUEUED";
        }
        jdbc.sql(
                        """
                update email_outbox set state = :state, subject = :subject, body = :body,
                       recipient = case when :state = 'QUEUED' then recipient else null end
                 where attempt_id = :id and state = 'HELD'
                """)
                .param("state", state)
                .param("subject", email == null ? null : email.subject())
                .param("body", email == null ? null : email.body())
                .param("id", end.attemptId())
                .update();
    }

    private static boolean isCompletion(Result result) {
        return result == Result.COMPLETED || result == Result.FORCED;
    }

    private void insertStart(StartEntry start) {
        ForcedRequestSummary forced = start.forced();
        jdbc.sql(
                        """
                insert into attempt_start (id, participant_id, requested_by, requested_at, reason, checks, checks_passed,
                    forced_request_id, forced_requested_by, forced_confirmed_by, forced_reason, correlation_id)
                values (:id, :pid, :by, :at, :reason, cast(:checks as jsonb), :passed, :fid, :fby, :fconf, :freason, :corr)
                """)
                .param("id", start.id())
                .param("pid", start.participantId())
                .param("by", start.requestedBy())
                .param("at", ts(start.requestedAt()))
                .param("reason", start.reason())
                .param("checks", JSON.writeValueAsString(start.checks()))
                .param("passed", start.checksPassed())
                .param("fid", forced == null ? null : forced.id())
                .param("fby", forced == null ? null : forced.requestedBy())
                .param("fconf", forced == null ? null : forced.confirmedBy())
                .param("freason", forced == null ? null : forced.reason())
                .param("corr", start.correlationId())
                .update();
    }

    private void insertEnd(EndEntry end) {
        jdbc.sql(
                        """
                insert into attempt_end (attempt_id, participant_id, result, finished_at, participant_status,
                    revoked_credentials, failed_revocations, disabled_accounts, disabled_user_ids, failed_accounts,
                    recovered, interruption_reason)
                values (:id, :pid, :result, :at, :status, :rev, :frev, :dis, cast(:ids as jsonb), :facc, :rec, :ir)
                """)
                .param("id", end.attemptId())
                .param("pid", end.participantId())
                .param("result", end.result().name())
                .param("at", ts(end.finishedAt()))
                .param("status", end.participantStatus().name())
                .param("rev", end.revokedCredentials())
                .param("frev", end.failedRevocations())
                .param("dis", end.disabledAccounts())
                .param("ids", JSON.writeValueAsString(end.disabledUserIds()))
                .param("facc", end.failedAccounts())
                .param("rec", end.recovered())
                .param("ir", end.interruptionReason())
                .update();
    }

    @Override
    public Optional<OffboardingRecord> find(UUID participantId, UUID attemptId) {
        return jdbc.sql(RECORD_SELECT + " where s.id = :id and s.participant_id = :pid and e.result <> 'VOID'")
                .param("id", attemptId)
                .param("pid", participantId)
                .query((rs, n) -> toRecord(rs))
                .optional();
    }

    @Override
    public Optional<OffboardingRecord> latestEnded(UUID participantId) {
        return jdbc.sql(RECORD_SELECT
                        + " where s.participant_id = :pid and e.result <> 'VOID' order by s.requested_at desc limit 1")
                .param("pid", participantId)
                .query((rs, n) -> toRecord(rs))
                .optional();
    }

    @Override
    public boolean changeFlowStartedBefore(UUID participantId) {
        return jdbc.sql(
                        """
                select exists (select 1 from attempt_start s left join attempt_end e on e.attempt_id = s.id
                                where s.participant_id = :pid and s.checks_passed
                                  and (e.result is null or e.result <> 'VOID'))
                """)
                .param("pid", participantId)
                .query(Boolean.class)
                .single();
    }

    @Override
    public NotificationState notification(UUID attemptId) {
        return jdbc.sql("select state from email_outbox where attempt_id = :id")
                .param("id", attemptId)
                .query(String.class)
                .optional()
                .map(JdbcAttempts::notificationOf)
                .orElse(NotificationState.NOT_APPLICABLE);
    }

    static NotificationState notificationOf(String outboxState) {
        if (outboxState == null) {
            return NotificationState.NOT_APPLICABLE;
        }
        return switch (outboxState) {
            case "QUEUED" -> NotificationState.QUEUED;
            case "SENT" -> NotificationState.SENT;
            case "NO_ADDRESS" -> NotificationState.NO_ADDRESS;
            default -> NotificationState.NOT_APPLICABLE;
        };
    }

    @Override
    public List<OpenAttempt> openAttempts(Instant triedBefore, int limit) {
        return jdbc.sql(
                        """
                select s.*, o.recipient, o.organization from attempt_start s
                  left join attempt_end e on e.attempt_id = s.id
                  left join recovery_try r on r.attempt_id = s.id
                  left join email_outbox o on o.attempt_id = s.id
                 where e.attempt_id is null
                   and not exists (select 1 from participant_lock l where l.participant_id = s.participant_id
                                      and l.owner_token = s.id and l.expires_at > now())
                   and (r.last_try is null or r.last_try < :before)
                 order by r.last_try nulls first, s.requested_at
                 limit :limit
                """)
                .param("before", ts(triedBefore))
                .param("limit", limit)
                .query((rs, n) -> new OpenAttempt(
                        toStart(rs), new HeldEmail(rs.getString("recipient"), rs.getString("organization"))))
                .list();
    }

    @Override
    public void markRecoveryTry(UUID attemptId, Instant at) {
        jdbc.sql(
                        """
                insert into recovery_try (attempt_id, last_try) values (:id, :at)
                on conflict (attempt_id) do update set last_try = excluded.last_try
                """)
                .param("id", attemptId)
                .param("at", ts(at))
                .update();
    }

    @Override
    public void ping() {
        jdbc.sql("select 1").query(Integer.class).single();
    }

    static StartEntry toStart(ResultSet rs) throws SQLException {
        UUID forcedId = uuid(rs, "forced_request_id");
        ForcedRequestSummary forced = forcedId == null
                ? null
                : new ForcedRequestSummary(
                        forcedId,
                        rs.getString("forced_requested_by"),
                        rs.getString("forced_confirmed_by"),
                        rs.getString("forced_reason"));
        List<CheckOutcome> checks = JSON.readValue(rs.getString("checks"), new TypeReference<List<CheckOutcome>>() {});
        return new StartEntry(
                uuid(rs, "id"),
                uuid(rs, "participant_id"),
                rs.getString("requested_by"),
                instant(rs, "requested_at"),
                rs.getString("reason"),
                checks,
                rs.getBoolean("checks_passed"),
                forced,
                rs.getString("correlation_id"));
    }

    static OffboardingRecord toRecord(ResultSet rs) throws SQLException {
        StartEntry start = toStart(rs);
        List<String> ids = JSON.readValue(rs.getString("disabled_user_ids"), new TypeReference<List<String>>() {});
        EndEntry end = new EndEntry(
                start.id(),
                start.participantId(),
                Result.valueOf(rs.getString("result")),
                instant(rs, "finished_at"),
                ParticipantStatus.valueOf(rs.getString("participant_status")),
                rs.getInt("revoked_credentials"),
                rs.getInt("failed_revocations"),
                rs.getInt("disabled_accounts"),
                ids,
                rs.getInt("failed_accounts"),
                rs.getBoolean("recovered"),
                rs.getString("interruption_reason"));
        return AttemptRecorder.record(start, end, notificationOf(rs.getString("outbox_state")));
    }

    private static String truncate(String value) {
        return value == null ? null : EmailRenderer.clean(value);
    }
}
