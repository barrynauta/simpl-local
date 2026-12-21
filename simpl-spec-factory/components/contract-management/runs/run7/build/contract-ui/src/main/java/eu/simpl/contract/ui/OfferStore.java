package eu.simpl.contract.ui;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Store access for offer presentations. */
@Repository
public class OfferStore {
    private final JdbcClient jdbc;

    public OfferStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Offer> find(String id) {
        return jdbc.sql("SELECT * FROM contract_offer WHERE contract_negotiation_id = :id")
                .param("id", id)
                .query(OfferStore::map)
                .optional();
    }

    /** Inserts; false when the id exists. */
    public boolean insert(String id, String humanReadable, String hash, Instant now) {
        return jdbc.sql("INSERT INTO contract_offer (contract_negotiation_id, human_readable, hash, status, version,"
                                + " created_date, last_updated_date) VALUES (:id, :hr, :h, 'CREATED', 0, :t, :t)"
                                + " ON CONFLICT (contract_negotiation_id) DO NOTHING")
                        .param("id", id)
                        .param("hr", humanReadable)
                        .param("h", hash)
                        .param("t", Timestamp.from(now))
                        .update()
                == 1;
    }

    /** Moves the copy from CREATED to the new status; false when it is no longer CREATED. */
    public boolean decide(String id, Offer.Status status, Instant now) {
        return jdbc.sql("UPDATE contract_offer SET status = :s, version = version + 1, last_updated_date = :t"
                                + " WHERE contract_negotiation_id = :id AND status = 'CREATED'")
                        .param("s", status.name())
                        .param("t", Timestamp.from(now))
                        .param("id", id)
                        .update()
                == 1;
    }

    public List<Offer> page(int page, int size) {
        return jdbc.sql(
                        "SELECT * FROM contract_offer ORDER BY created_date DESC, contract_negotiation_id LIMIT :l OFFSET :o")
                .param("l", size)
                .param("o", (long) page * size)
                .query(OfferStore::map)
                .list();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM contract_offer").query(Long.class).single();
    }

    /** CREATED offers created at or before the limit, after the keyset position, oldest first (D15). */
    public List<Offer> timedOut(Instant createdBefore, Instant afterDate, String afterId, int limit) {
        return jdbc.sql("SELECT * FROM contract_offer WHERE status = 'CREATED' AND created_date <= :b"
                        + " AND (created_date, contract_negotiation_id) > (:ad, :ai)"
                        + " ORDER BY created_date, contract_negotiation_id LIMIT :l")
                .param("b", Timestamp.from(createdBefore))
                .param("ad", Timestamp.from(afterDate))
                .param("ai", afterId)
                .param("l", limit)
                .query(OfferStore::map)
                .list();
    }

    static Offer map(ResultSet rs, int row) throws SQLException {
        return new Offer(
                rs.getString("contract_negotiation_id"),
                rs.getString("human_readable"),
                rs.getString("hash"),
                Offer.Status.valueOf(rs.getString("status")),
                rs.getLong("version"),
                rs.getTimestamp("created_date").toInstant(),
                rs.getTimestamp("last_updated_date").toInstant());
    }
}
