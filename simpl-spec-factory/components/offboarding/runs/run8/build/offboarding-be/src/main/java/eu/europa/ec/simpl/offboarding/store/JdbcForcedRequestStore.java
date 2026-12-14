package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.domain.RequestState;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Forced requests in PostgreSQL; at most one PENDING per participant (partial unique index). */
@Repository
public class JdbcForcedRequestStore implements ForcedRequestStore {

    private static final String COLUMNS = "id, participant_id, state, reason, based_on_offboarding_id, requested_by,"
            + " requested_at, expires_at, confirmed_by, offboarding_id, cancelled_by";

    private final JdbcTemplate jdbc;

    public JdbcForcedRequestStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean insertPending(ForcedRequest r) {
        try {
            StoreGuard.run(
                    "recording a forced request",
                    () -> jdbc.update(
                            "INSERT INTO forced_request (" + COLUMNS
                                    + ") VALUES (?, ?, 'PENDING', ?, ?, ?, ?, ?, NULL, NULL," + " NULL)",
                            r.id(),
                            r.participantId(),
                            r.reason(),
                            r.basedOnOffboardingId(),
                            r.requestedBy(),
                            Timestamp.from(r.requestedAt()),
                            Timestamp.from(r.expiresAt())));
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public Optional<ForcedRequest> find(UUID participantId, UUID requestId) {
        return StoreGuard.call("reading a forced request", () -> jdbc
                .query(
                        "SELECT " + COLUMNS + " FROM forced_request WHERE id = ? AND participant_id = ?",
                        JdbcForcedRequestStore::map,
                        requestId,
                        participantId)
                .stream()
                .findFirst());
    }

    @Override
    public List<ForcedRequest> list(UUID participantId, int limit) {
        return StoreGuard.call(
                "listing forced requests",
                () -> jdbc.query(
                        "SELECT " + COLUMNS + " FROM forced_request WHERE participant_id = ?"
                                + " ORDER BY requested_at DESC, id DESC LIMIT ?",
                        JdbcForcedRequestStore::map,
                        participantId,
                        limit));
    }

    @Override
    public boolean pendingExists(UUID participantId, Instant now) {
        return StoreGuard.call(
                "reading forced requests",
                () -> Boolean.TRUE.equals(jdbc.queryForObject(
                        "SELECT EXISTS (SELECT 1 FROM forced_request WHERE participant_id = ? AND state = 'PENDING'"
                                + " AND expires_at > ?)",
                        Boolean.class,
                        participantId,
                        Timestamp.from(now))));
    }

    @Override
    public boolean cancel(UUID participantId, UUID requestId, String cancelledBy, Instant now) {
        return StoreGuard.call(
                "cancelling a forced request",
                () -> jdbc.update(
                                "UPDATE forced_request SET state = 'CANCELLED', cancelled_by = ? WHERE id = ?"
                                        + " AND participant_id = ? AND state = 'PENDING' AND expires_at > ?",
                                cancelledBy,
                                requestId,
                                participantId,
                                Timestamp.from(now))
                        == 1);
    }

    void confirm(Confirmation confirmation) {
        int updated = jdbc.update(
                "UPDATE forced_request SET state = 'CONFIRMED', confirmed_by = ?, offboarding_id = ?"
                        + " WHERE id = ? AND state = 'PENDING'",
                confirmation.confirmedBy(),
                confirmation.offboardingId(),
                confirmation.requestId());
        if (updated != 1) {
            throw new IllegalStateException("The forced request is no longer pending");
        }
    }

    @Override
    public int expire(Instant now) {
        return StoreGuard.call(
                "expiring forced requests",
                () -> jdbc.update(
                        "UPDATE forced_request SET state = 'EXPIRED' WHERE state = 'PENDING' AND expires_at <= ?",
                        Timestamp.from(now)));
    }

    @Override
    public void expireFor(UUID participantId, Instant now) {
        StoreGuard.run(
                "expiring forced requests",
                () -> jdbc.update(
                        "UPDATE forced_request SET state = 'EXPIRED' WHERE participant_id = ? AND state = 'PENDING'"
                                + " AND expires_at <= ?",
                        participantId,
                        Timestamp.from(now)));
    }

    @Override
    public RequestState stateOf(UUID requestId) {
        return StoreGuard.call(
                "reading a forced request",
                () ->
                        jdbc
                                .query(
                                        "SELECT state FROM forced_request WHERE id = ?",
                                        (rs, n) -> rs.getString(1),
                                        requestId)
                                .stream()
                                .findFirst()
                                .map(RequestState::valueOf)
                                .orElse(null));
    }

    private static ForcedRequest map(ResultSet rs, int row) throws SQLException {
        return new ForcedRequest(
                rs.getObject("id", UUID.class),
                rs.getObject("participant_id", UUID.class),
                RequestState.valueOf(rs.getString("state")),
                rs.getString("reason"),
                rs.getObject("based_on_offboarding_id", UUID.class),
                rs.getString("requested_by"),
                rs.getTimestamp("requested_at").toInstant(),
                rs.getTimestamp("expires_at").toInstant(),
                rs.getString("confirmed_by"),
                rs.getObject("offboarding_id", UUID.class),
                rs.getString("cancelled_by"));
    }
}
