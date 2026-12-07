package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.Types.RequestState;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Forced off-boarding requests (AD-20); at most one PENDING per participant (unique index). */
@Repository
public class ForcedRequestStore {

    private final JdbcClient jdbc;

    public ForcedRequestStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** One request (schema ForcedOffboardingRequest). */
    public record Request(UUID id, UUID participantId, RequestState state, String reason, UUID basedOnOffboardingId,
                          String requestedBy, Instant requestedAt, Instant expiresAt, String confirmedBy, String cancelledBy,
                          UUID offboardingId) {

        /** The state as listed: a PENDING request past its expiry is EXPIRED (D112). */
        public RequestState effectiveState(Instant now) {
            return state == RequestState.PENDING && !now.isBefore(expiresAt) ? RequestState.EXPIRED : state;
        }

        public Map<String, Object> toJson(Instant now) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("id", id.toString());
            body.put("participantId", participantId.toString());
            body.put("state", effectiveState(now).name());
            body.put("reason", reason);
            body.put("basedOnOffboardingId", basedOnOffboardingId.toString());
            body.put("requestedBy", requestedBy);
            body.put("requestedAt", requestedAt.toString());
            body.put("expiresAt", expiresAt.toString());
            if (confirmedBy != null && state == RequestState.CONFIRMED) {
                body.put("confirmedBy", confirmedBy);
                body.put("offboardingId", offboardingId.toString());
            }
            if (cancelledBy != null && state == RequestState.CANCELLED) {
                body.put("cancelledBy", cancelledBy);
            }
            return body;
        }
    }

    public void insert(Request r) {
        jdbc.sql("""
                INSERT INTO forced_request (id, participant_id, state, reason, based_on_offboarding_id, requested_by, requested_at, expires_at)
                VALUES (?, ?, 'PENDING', ?, ?, ?, ?, ?)""")
                .params(r.id(), r.participantId(), r.reason(), r.basedOnOffboardingId(), r.requestedBy(),
                        Timestamp.from(r.requestedAt()), Timestamp.from(r.expiresAt()))
                .update();
    }

    public Optional<Request> find(UUID participantId, UUID id) {
        return jdbc.sql("SELECT * FROM forced_request WHERE id = ? AND participant_id = ?")
                .params(id, participantId).query(ForcedRequestStore::map).optional();
    }

    public List<Request> list(UUID participantId, int limit) {
        return jdbc.sql("SELECT * FROM forced_request WHERE participant_id = ? ORDER BY requested_at DESC, id DESC LIMIT ?")
                .params(participantId, limit).query(ForcedRequestStore::map).list();
    }

    public boolean hasPending(UUID participantId, Instant now) {
        Integer n = jdbc.sql("SELECT count(*) FROM forced_request WHERE participant_id = ? AND state = 'PENDING' AND expires_at > ?")
                .params(participantId, Timestamp.from(now)).query(Integer.class).single();
        return n != null && n > 0;
    }

    /** Sets PENDING requests past their expiry to EXPIRED; for one participant or, with null, for all. */
    public int expireDue(UUID participantId, Instant now) {
        if (participantId == null) {
            return jdbc.sql("UPDATE forced_request SET state = 'EXPIRED' WHERE state = 'PENDING' AND expires_at <= ?")
                    .params(Timestamp.from(now)).update();
        }
        return jdbc.sql("UPDATE forced_request SET state = 'EXPIRED' WHERE participant_id = ? AND state = 'PENDING' AND expires_at <= ?")
                .params(participantId, Timestamp.from(now)).update();
    }

    /** PENDING to CANCELLED; false when the request was not pending. */
    public boolean cancel(UUID id, String by, Instant now) {
        return jdbc.sql("UPDATE forced_request SET state = 'CANCELLED', cancelled_by = ? WHERE id = ? AND state = 'PENDING' AND expires_at > ?")
                .params(by, id, Timestamp.from(now)).update() == 1;
    }

    /** PENDING to CONFIRMED with the attempt it started; false when the request was not pending. */
    public boolean confirm(UUID id, String by, UUID offboardingId) {
        return jdbc.sql("UPDATE forced_request SET state = 'CONFIRMED', confirmed_by = ?, offboarding_id = ? WHERE id = ? AND state = 'PENDING'")
                .params(by, offboardingId, id).update() == 1;
    }

    static Request map(ResultSet rs, int row) throws SQLException {
        return new Request(rs.getObject("id", UUID.class), rs.getObject("participant_id", UUID.class),
                RequestState.valueOf(rs.getString("state")), rs.getString("reason"), rs.getObject("based_on_offboarding_id", UUID.class),
                rs.getString("requested_by"), rs.getTimestamp("requested_at").toInstant(), rs.getTimestamp("expires_at").toInstant(),
                rs.getString("confirmed_by"), rs.getString("cancelled_by"), rs.getObject("offboarding_id", UUID.class));
    }
}
