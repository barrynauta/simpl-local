package eu.simpl.contract.ui.store;

import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.domain.OfferStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Store access for offer presentations, parameterised SQL only. */
@Repository
public class ContractOfferStore {

    private static final String COLUMNS =
            "contract_negotiation_id, human_readable, hash, status, created_date, last_updated_date, version";

    private final JdbcClient jdbc;

    public ContractOfferStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** @return false when an offer with this id exists already */
    public boolean insert(ContractOffer o) {
        return jdbc.sql("INSERT INTO contract_offer (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, 0)"
                                + " ON CONFLICT (contract_negotiation_id) DO NOTHING")
                        .params(
                                o.contractNegotiationId(),
                                o.humanReadable(),
                                o.hash(),
                                o.status().name(),
                                ts(o.createdDate()),
                                ts(o.lastUpdatedDate()))
                        .update()
                == 1;
    }

    public Optional<ContractOffer> find(String id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM contract_offer WHERE contract_negotiation_id = ?")
                .param(id)
                .query(ContractOfferStore::map)
                .optional();
    }

    public List<ContractOffer> page(int page, int size) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM contract_offer"
                        + " ORDER BY last_updated_date DESC, contract_negotiation_id LIMIT ? OFFSET ?")
                .params(size, (long) page * size)
                .query(ContractOfferStore::map)
                .list();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM contract_offer").query(Long.class).single();
    }

    /** Changes the status only when it is still CREATED with the same version. */
    public boolean decide(String id, long version, OfferStatus status, Instant now) {
        return jdbc.sql("UPDATE contract_offer SET status = ?, last_updated_date = ?, version = version + 1"
                                + " WHERE contract_negotiation_id = ? AND version = ? AND status = 'CREATED'")
                        .params(status.name(), ts(now), id, version)
                        .update()
                == 1;
    }

    /** One page of timed-out offers after the cursor, ordered by creation, so a round reaches all (D15). */
    public List<ContractOffer> timedOut(Instant createdBefore, Instant afterCreated, String afterId, int limit) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM contract_offer WHERE status = 'CREATED' AND created_date <= ?"
                        + " AND (created_date, contract_negotiation_id) > (?, ?)"
                        + " ORDER BY created_date, contract_negotiation_id LIMIT ?")
                .params(ts(createdBefore), ts(afterCreated), afterId, limit)
                .query(ContractOfferStore::map)
                .list();
    }

    public void markTimeoutAttempt(String id, Instant now) {
        jdbc.sql("UPDATE contract_offer SET last_timeout_attempt_at = ? WHERE contract_negotiation_id = ?")
                .params(ts(now), id)
                .update();
    }

    private static Timestamp ts(Instant i) {
        return i == null ? null : Timestamp.from(i);
    }

    static ContractOffer map(ResultSet rs, int row) throws SQLException {
        return new ContractOffer(
                rs.getString("contract_negotiation_id"),
                rs.getString("human_readable"),
                rs.getString("hash"),
                OfferStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("created_date").toInstant(),
                rs.getTimestamp("last_updated_date").toInstant(),
                rs.getLong("version"));
    }
}
