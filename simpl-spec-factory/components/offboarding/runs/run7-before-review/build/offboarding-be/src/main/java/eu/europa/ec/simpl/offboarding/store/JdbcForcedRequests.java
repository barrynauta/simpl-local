package eu.europa.ec.simpl.offboarding.store;

import static eu.europa.ec.simpl.offboarding.store.Sql.instant;
import static eu.europa.ec.simpl.offboarding.store.Sql.ts;
import static eu.europa.ec.simpl.offboarding.store.Sql.uuid;

import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import eu.europa.ec.simpl.offboarding.service.Stores;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** Forced off-boarding requests; at most one PENDING per participant (unique index). */
public class JdbcForcedRequests implements Stores.ForcedRequests {
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;

    public JdbcForcedRequests(JdbcClient jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    @Override
    public boolean insert(ForcedRequest r, Instant now) {
        try {
            tx.executeWithoutResult(status -> {
                jdbc.sql(
                                """
                        update forced_request set state = 'EXPIRED', updated_at = now()
                         where participant_id = :pid and state = 'PENDING' and expires_at <= :now
                        """)
                        .param("pid", r.participantId())
                        .param("now", ts(now))
                        .update();
                jdbc.sql(
                                """
                        insert into forced_request (id, participant_id, state, reason, based_on_offboarding_id,
                                                    requested_by, requested_at, expires_at)
                        values (:id, :pid, 'PENDING', :reason, :based, :by, :at, :exp)
                        """)
                        .param("id", r.id())
                        .param("pid", r.participantId())
                        .param("reason", r.reason())
                        .param("based", r.basedOnOffboardingId())
                        .param("by", r.requestedBy())
                        .param("at", ts(r.requestedAt()))
                        .param("exp", ts(r.expiresAt()))
                        .update();
            });
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public Optional<ForcedRequest> find(UUID participantId, UUID requestId) {
        return jdbc.sql("select * from forced_request where id = :id and participant_id = :pid")
                .param("id", requestId)
                .param("pid", participantId)
                .query((rs, n) -> toRequest(rs))
                .optional();
    }

    @Override
    public List<ForcedRequest> list(UUID participantId, int limit) {
        return jdbc.sql(
                        """
                select * from forced_request where participant_id = :pid
                 order by requested_at desc, id limit :limit
                """)
                .param("pid", participantId)
                .param("limit", limit)
                .query((rs, n) -> toRequest(rs))
                .list();
    }

    @Override
    public boolean pendingExists(UUID participantId, Instant now) {
        return jdbc.sql(
                        """
                select exists (select 1 from forced_request
                                where participant_id = :pid and state = 'PENDING' and expires_at > :now)
                """)
                .param("pid", participantId)
                .param("now", ts(now))
                .query(Boolean.class)
                .single();
    }

    @Override
    public boolean confirm(UUID requestId, String confirmedBy, UUID offboardingId, Instant now) {
        return jdbc.sql(
                                """
                update forced_request set state = 'CONFIRMED', confirmed_by = :by, offboarding_id = :oid,
                       updated_at = now()
                 where id = :id and state = 'PENDING' and expires_at > :now
                """)
                        .param("by", confirmedBy)
                        .param("oid", offboardingId)
                        .param("id", requestId)
                        .param("now", ts(now))
                        .update()
                == 1;
    }

    @Override
    public boolean cancel(UUID requestId, String cancelledBy, Instant now) {
        return jdbc.sql(
                                """
                update forced_request set state = 'CANCELLED', cancelled_by = :by, updated_at = now()
                 where id = :id and state = 'PENDING' and expires_at > :now
                """)
                        .param("by", cancelledBy)
                        .param("id", requestId)
                        .param("now", ts(now))
                        .update()
                == 1;
    }

    @Override
    public int expireDue(Instant now) {
        return jdbc.sql(
                        """
                update forced_request set state = 'EXPIRED', updated_at = now()
                 where state = 'PENDING' and expires_at <= :now
                """)
                .param("now", ts(now))
                .update();
    }

    static ForcedRequest toRequest(ResultSet rs) throws SQLException {
        return new ForcedRequest(
                uuid(rs, "id"),
                uuid(rs, "participant_id"),
                RequestState.valueOf(rs.getString("state")),
                rs.getString("reason"),
                uuid(rs, "based_on_offboarding_id"),
                rs.getString("requested_by"),
                instant(rs, "requested_at"),
                instant(rs, "expires_at"),
                rs.getString("confirmed_by"),
                uuid(rs, "offboarding_id"),
                rs.getString("cancelled_by"));
    }
}
