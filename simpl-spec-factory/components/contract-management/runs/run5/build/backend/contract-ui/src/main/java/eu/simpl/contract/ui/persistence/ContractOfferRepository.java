package eu.simpl.contract.ui.persistence;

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

/** Store access for contract offers (CODE-47). */
@Repository
public class ContractOfferRepository {

    private static final String COLUMNS =
            "contract_negotiation_id, human_readable, hash, status, created_date, last_updated_date";

    private final JdbcClient jdbc;

    public ContractOfferRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean insertIfAbsent(ContractOffer o) {
        return jdbc.sql("INSERT INTO contract_offer (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?)"
                                + " ON CONFLICT (contract_negotiation_id) DO NOTHING")
                        .params(
                                o.contractNegotiationId(),
                                o.humanReadable(),
                                o.hash(),
                                o.status().name(),
                                Timestamp.from(o.createdDate()),
                                Timestamp.from(o.lastUpdatedDate()))
                        .update()
                == 1;
    }

    public Optional<ContractOffer> find(String negotiationId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM contract_offer WHERE contract_negotiation_id = ?")
                .param(negotiationId)
                .query(ContractOfferRepository::map)
                .optional();
    }

    /** Changes the status only when it is still the expected one. */
    public boolean changeStatus(String negotiationId, OfferStatus expected, OfferStatus next, Instant now) {
        return jdbc.sql("UPDATE contract_offer SET status = ?, last_updated_date = ?"
                                + " WHERE contract_negotiation_id = ? AND status = ?")
                        .params(next.name(), Timestamp.from(now), negotiationId, expected.name())
                        .update()
                == 1;
    }

    public List<ContractOffer> page(int limit, long offset) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM contract_offer"
                        + " ORDER BY last_updated_date DESC, contract_negotiation_id LIMIT ? OFFSET ?")
                .params(limit, offset)
                .query(ContractOfferRepository::map)
                .list();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM contract_offer").query(Long.class).single();
    }

    /** Open offers created at or before the limit, after the keyset position, oldest first (D15). */
    public List<ContractOffer> expired(Instant createdBefore, Instant afterDate, String afterId, int limit) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM contract_offer WHERE status = 'CREATED' AND created_date <= ?"
                        + " AND (created_date, contract_negotiation_id) > (?, ?)"
                        + " ORDER BY created_date, contract_negotiation_id LIMIT ?")
                .params(Timestamp.from(createdBefore), Timestamp.from(afterDate), afterId, limit)
                .query(ContractOfferRepository::map)
                .list();
    }

    static ContractOffer map(ResultSet rs, int row) throws SQLException {
        return new ContractOffer(
                rs.getString("contract_negotiation_id"),
                rs.getString("human_readable"),
                rs.getString("hash"),
                OfferStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("created_date").toInstant(),
                rs.getTimestamp("last_updated_date").toInstant());
    }
}
