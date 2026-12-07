package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.Model.Check;
import eu.simpl.offboarding.domain.Model.CheckOutcome;
import eu.simpl.offboarding.domain.Model.ForcedSummary;
import eu.simpl.offboarding.domain.Model.NotificationState;
import eu.simpl.offboarding.domain.Model.Outcome;
import eu.simpl.offboarding.domain.Model.ParticipantStatus;
import eu.simpl.offboarding.domain.Model.RequestState;
import eu.simpl.offboarding.domain.Model.Result;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The PostgreSQL store (E104): append-only attempt entries, forced requests, the lock and the e-mail outbox. */
@Repository
public class Store {
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final JsonMapper mapper;

    public Store(JdbcClient jdbc, TransactionTemplate tx, JsonMapper mapper) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.mapper = mapper;
    }

    /** The start entry of an attempt (AD-24): who, when, why, the check outcomes, the forced request. */
    public record Start(String id, String participantId, String requestedBy, Instant requestedAt, String reason,
                        List<CheckOutcome> checks, ForcedSummary forced, String lockOwner, String organization) {
    }

    /** The end entry. */
    public record End(Result result, ParticipantStatus status, Instant finishedAt, int revoked, int failedRevocations,
                      List<String> disabledUserIds, int failedAccounts, boolean recovered, String interruptionReason) {
    }

    // ---- attempts ----

    public void writeStart(Start s, String recipient) {
        tx.executeWithoutResult(t -> {
            insertStart(s);
            jdbc.sql("insert into email_outbox (offboarding_id, participant_id, state, recipient, organization,"
                            + " created_at) values (?, ?, 'HELD', ?, ?, ?)")
                    .params(uuid(s.id()), uuid(s.participantId()), recipient, s.organization(), ts(s.requestedAt()))
                    .update();
        });
    }

    /** A STOPPED attempt is written in one go; a confirmed forced request is closed in the same transaction. */
    public void writeStopped(Start s, End e, String confirmRequestId) {
        tx.executeWithoutResult(t -> {
            insertStart(s);
            insertEnd(s.id(), s.participantId(), e);
            if (confirmRequestId != null) {
                confirmRequest(confirmRequestId, s.requestedBy(), s.id());
            }
        });
    }

    /**
     * Writes the end entry and releases or drops the e-mail in one transaction. Returns false when another attempt
     * already recorded COMPLETED or FORCED for the participant (A39); nothing is written then.
     */
    public boolean writeEnd(String id, String participantId, End e, String subject, String body,
                            boolean noAddress, String correlationId) {
        try {
            return Boolean.TRUE.equals(tx.execute(t -> {
                insertEnd(id, participantId, e);
                boolean complete = e.result() == Result.COMPLETED || e.result() == Result.FORCED;
                String state = complete ? (noAddress ? "NO_ADDRESS" : "QUEUED") : "DROPPED";
                jdbc.sql("update email_outbox set state = ?, subject = ?, body = ?, correlation_id = ?,"
                                + " recipient = case when ? then recipient else null end where offboarding_id = ?")
                        .params(state, complete ? subject : null, complete ? body : null, correlationId,
                                complete && !noAddress, uuid(id)).update();
                return true;
            }));
        } catch (DuplicateKeyException ex) {
            return false;
        }
    }

    /** Closes a start entry as void: not an attempt, never returned (AD-24). */
    public void closeVoid(String id, String participantId, Instant at) {
        tx.executeWithoutResult(t -> {
            jdbc.sql("insert into attempt_end (id, participant_id, kind, finished_at) values (?, ?, 'VOID', ?)"
                            + " on conflict (id) do nothing")
                    .params(uuid(id), uuid(participantId), ts(at)).update();
            jdbc.sql("update email_outbox set state = 'DROPPED', recipient = null where offboarding_id = ?")
                    .params(uuid(id)).update();
        });
    }

    private void insertStart(Start s) {
        jdbc.sql("insert into attempt_start (id, participant_id, requested_by, requested_at, reason, checks,"
                        + " forced_request, lock_owner, organization, started_at)"
                        + " values (?, ?, ?, ?, ?, cast(? as jsonb), cast(? as jsonb), ?, ?, now())")
                .params(uuid(s.id()), uuid(s.participantId()), s.requestedBy(), ts(s.requestedAt()), s.reason(),
                        checksJson(s.checks()), forcedJson(s.forced()), uuid(s.lockOwner()), s.organization())
                .update();
    }

    private void insertEnd(String id, String participantId, End e) {
        boolean complete = e.result() == Result.COMPLETED || e.result() == Result.FORCED;
        jdbc.sql("insert into attempt_end (id, participant_id, kind, finished_at, result, participant_status,"
                        + " revoked_credentials, failed_revocations, disabled_user_ids, failed_accounts, recovered,"
                        + " interruption_reason, completed_participant)"
                        + " values (?, ?, 'RECORDED', ?, ?, ?, ?, ?, cast(? as jsonb), ?, ?, ?, ?)")
                .params(uuid(id), uuid(participantId), ts(e.finishedAt()), e.result().name(), e.status().name(),
                        e.revoked(), e.failedRevocations(), mapper.writeValueAsString(e.disabledUserIds()),
                        e.failedAccounts(), e.recovered(), e.interruptionReason(),
                        complete ? uuid(participantId) : null)
                .update();
    }

    public Optional<Attempt> findAttempt(String id) {
        return jdbc.sql("select s.*, e.finished_at, e.result, e.participant_status, e.revoked_credentials,"
                        + " e.failed_revocations, e.disabled_user_ids, e.failed_accounts, e.recovered,"
                        + " e.interruption_reason, o.state as mail_state from attempt_start s"
                        + " join attempt_end e on e.id = s.id and e.kind = 'RECORDED'"
                        + " left join email_outbox o on o.offboarding_id = s.id where s.id = ?")
                .param(uuid(id)).query((rs, n) -> attempt(rs)).optional();
    }

    /** The latest recorded attempt of a participant (result and checks), if any. */
    public Optional<Attempt> latestAttempt(String participantId) {
        return jdbc.sql("select s.*, e.finished_at, e.result, e.participant_status, e.revoked_credentials,"
                        + " e.failed_revocations, e.disabled_user_ids, e.failed_accounts, e.recovered,"
                        + " e.interruption_reason, o.state as mail_state from attempt_start s"
                        + " join attempt_end e on e.id = s.id and e.kind = 'RECORDED'"
                        + " left join email_outbox o on o.offboarding_id = s.id where s.participant_id = ?"
                        + " order by e.finished_at desc, s.requested_at desc limit 1")
                .param(uuid(participantId)).query((rs, n) -> attempt(rs)).optional();
    }

    /** m22: a recorded attempt whose checks passed (it has a start entry that is not void) or a confirmed request. */
    public boolean checksPassedBefore(String participantId) {
        Integer n = jdbc.sql("select count(*) from attempt_start s left join attempt_end e on e.id = s.id"
                        + " where s.participant_id = ? and (e.kind is null or e.kind = 'RECORDED')"
                        + " and (e.result is null or e.result <> 'STOPPED')")
                .param(uuid(participantId)).query(Integer.class).single();
        return n != null && n > 0;
    }

    private Attempt attempt(ResultSet rs) throws SQLException {
        String mail = rs.getString("mail_state");
        Result result = Result.valueOf(rs.getString("result"));
        String forced = rs.getString("forced_request");
        return new Attempt(rs.getString("id"), rs.getString("participant_id"),
                ParticipantStatus.valueOf(rs.getString("participant_status")), rs.getString("requested_by"),
                rs.getTimestamp("requested_at").toInstant(), rs.getTimestamp("finished_at").toInstant(),
                rs.getString("reason"), result, checks(rs.getString("checks")), rs.getInt("revoked_credentials"),
                rs.getInt("failed_revocations"),
                mapper.readValue(rs.getString("disabled_user_ids"), new TypeReference<List<String>>() { }),
                rs.getInt("failed_accounts"), notification(result, mail), rs.getBoolean("recovered"),
                forced == null ? null : mapper.readValue(forced, ForcedSummary.class),
                rs.getString("interruption_reason"));
    }

    static NotificationState notification(Result result, String mailState) {
        if (result != Result.COMPLETED && result != Result.FORCED || mailState == null) {
            return NotificationState.NOT_APPLICABLE;
        }
        return switch (mailState) {
            case "SENT" -> NotificationState.SENT;
            case "NO_ADDRESS" -> NotificationState.NO_ADDRESS;
            case "QUEUED" -> NotificationState.QUEUED;
            default -> NotificationState.NOT_APPLICABLE;
        };
    }

    // ---- lock (AD-16, C19, M6) ----

    /** Takes the lock when free or expired; returns false when another live attempt holds it. */
    public boolean lock(String participantId, String owner, Instant expiresAt) {
        List<String> got = jdbc.sql("insert into participant_lock (participant_id, owner, expires_at) values (?, ?, ?)"
                        + " on conflict (participant_id) do update set owner = excluded.owner,"
                        + " expires_at = excluded.expires_at where participant_lock.expires_at < now()"
                        + " returning owner")
                .params(uuid(participantId), uuid(owner), ts(expiresAt)).query(String.class).list();
        return !got.isEmpty();
    }

    public void unlock(String participantId, String owner) {
        jdbc.sql("delete from participant_lock where participant_id = ? and owner = ?")
                .params(uuid(participantId), uuid(owner)).update();
    }

    public boolean locked(String participantId) {
        Integer n = jdbc.sql("select count(*) from participant_lock where participant_id = ? and expires_at >= now()")
                .param(uuid(participantId)).query(Integer.class).single();
        return n != null && n > 0;
    }

    // ---- forced requests (AD-20) ----

    public void insertRequest(ForcedRequest r) {
        jdbc.sql("insert into forced_request (id, participant_id, state, reason, based_on, requested_by,"
                        + " requested_at, expires_at) values (?, ?, 'PENDING', ?, ?, ?, ?, ?)")
                .params(uuid(r.id()), uuid(r.participantId()), r.reason(), uuid(r.basedOn()), r.requestedBy(),
                        ts(r.requestedAt()), ts(r.expiresAt())).update();
    }

    public Optional<ForcedRequest> findRequest(String participantId, String id) {
        return jdbc.sql("select * from forced_request where id = ? and participant_id = ?")
                .params(uuid(id), uuid(participantId)).query((rs, n) -> request(rs)).optional();
    }

    public List<ForcedRequest> listRequests(String participantId, List<RequestState> states) {
        List<String> names = states.stream().map(Enum::name).toList();
        return jdbc.sql("select * from forced_request where participant_id = ?"
                        + (names.isEmpty() ? "" : " and state in (:states)").replace(":states",
                        String.join(",", names.stream().map(s -> "'" + s + "'").toList()))
                        + " order by requested_at desc, id desc limit 100")
                .param(uuid(participantId)).query((rs, n) -> request(rs)).list();
    }

    public boolean pendingExists(String participantId) {
        Integer n = jdbc.sql("select count(*) from forced_request where participant_id = ? and state = 'PENDING'")
                .param(uuid(participantId)).query(Integer.class).single();
        return n != null && n > 0;
    }

    /** Sets PENDING requests past expiresAt to EXPIRED; for one participant, or all when null. */
    public int expire(String participantId, Instant now) {
        String sql = "update forced_request set state = 'EXPIRED' where state = 'PENDING' and expires_at <= ?";
        return participantId == null ? jdbc.sql(sql).param(ts(now)).update()
                : jdbc.sql(sql + " and participant_id = ?").params(ts(now), uuid(participantId)).update();
    }

    public boolean cancelRequest(String id, String by) {
        return jdbc.sql("update forced_request set state = 'CANCELLED', cancelled_by = ? where id = ?"
                + " and state = 'PENDING'").params(by, uuid(id)).update() == 1;
    }

    public void confirmRequest(String id, String by, String offboardingId) {
        jdbc.sql("update forced_request set state = 'CONFIRMED', confirmed_by = ?, offboarding_id = ? where id = ?"
                + " and state = 'PENDING'").params(by, uuid(offboardingId), uuid(id)).update();
    }

    /** Start entry and confirmation of the request in one transaction. */
    public void writeStartConfirming(Start s, String recipient, String requestId) {
        tx.executeWithoutResult(t -> {
            writeStart(s, recipient);
            confirmRequest(requestId, s.requestedBy(), s.id());
        });
    }

    private ForcedRequest request(ResultSet rs) throws SQLException {
        return new ForcedRequest(rs.getString("id"), rs.getString("participant_id"),
                RequestState.valueOf(rs.getString("state")), rs.getString("reason"), rs.getString("based_on"),
                rs.getString("requested_by"), rs.getTimestamp("requested_at").toInstant(),
                rs.getTimestamp("expires_at").toInstant(), rs.getString("confirmed_by"),
                rs.getString("offboarding_id"), rs.getString("cancelled_by"));
    }

    // ---- outbox (AD-13) ----

    public record Mail(String offboardingId, String recipient, String subject, String body, String correlationId) {
    }

    public List<Mail> queuedMail(int limit) {
        return jdbc.sql("select offboarding_id, recipient, subject, body, correlation_id from email_outbox"
                        + " where state = 'QUEUED' order by created_at limit ?")
                .param(limit).query((rs, n) -> new Mail(rs.getString(1), rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getString(5))).list();
    }

    /** m24: once SENT, the recipient and the body are deleted. */
    public void markSent(String offboardingId, Instant at) {
        jdbc.sql("update email_outbox set state = 'SENT', sent_at = ?, recipient = null, subject = null, body = null"
                + " where offboarding_id = ? and state = 'QUEUED'").params(ts(at), uuid(offboardingId)).update();
    }

    public record OpenStart(String id, String participantId, ForcedSummary forced, String organization,
                            String recipient) {
    }

    /** Start entries without an end entry, older than the cutoff, whose lock is no longer held (AD-24). */
    public List<OpenStart> openStarts(Instant cutoff) {
        return jdbc.sql("select s.id, s.participant_id, s.forced_request, s.organization, o.recipient"
                        + " from attempt_start s left join attempt_end e on e.id = s.id"
                        + " left join email_outbox o on o.offboarding_id = s.id"
                        + " where e.id is null and s.started_at < ? and not exists (select 1 from participant_lock l"
                        + " where l.owner = s.lock_owner and l.expires_at >= now()) limit 50")
                .param(ts(cutoff)).query((rs, n) -> new OpenStart(rs.getString(1), rs.getString(2),
                        rs.getString(3) == null ? null : mapper.readValue(rs.getString(3), ForcedSummary.class),
                        rs.getString(4), rs.getString(5))).list();
    }

    /** A job lock across instances (E110): true when this owner may run the job now. */
    public boolean jobLock(String name, String owner, Instant until) {
        return !jdbc.sql("insert into job_lock (name, owner, expires_at) values (?, ?, ?) on conflict (name) do update"
                        + " set owner = excluded.owner, expires_at = excluded.expires_at"
                        + " where job_lock.expires_at < now() or job_lock.owner = excluded.owner returning owner")
                .params(name, uuid(owner), ts(until)).query(String.class).list().isEmpty();
    }

    // ---- json helpers ----

    String checksJson(List<CheckOutcome> checks) {
        ArrayNode arr = mapper.createArrayNode();
        for (CheckOutcome c : checks) {
            ObjectNode o = arr.addObject();
            o.put("check", c.check().name());
            o.put("outcome", c.outcome().name());
            if (c.activeCount() != null) {
                o.put("activeCount", c.activeCount());
            }
        }
        return mapper.writeValueAsString(arr);
    }

    List<CheckOutcome> checks(String json) {
        List<CheckOutcome> out = new ArrayList<>();
        for (JsonNode n : mapper.readTree(json)) {
            out.add(new CheckOutcome(Check.valueOf(n.path("check").asString()),
                    Outcome.valueOf(n.path("outcome").asString()),
                    n.has("activeCount") ? n.get("activeCount").asInt() : null));
        }
        return out;
    }

    private String forcedJson(ForcedSummary f) {
        return f == null ? null : mapper.writeValueAsString(f);
    }

    static UUID uuid(String s) {
        return s == null ? null : UUID.fromString(s);
    }

    static Timestamp ts(Instant i) {
        return i == null ? null : Timestamp.from(i);
    }
}
