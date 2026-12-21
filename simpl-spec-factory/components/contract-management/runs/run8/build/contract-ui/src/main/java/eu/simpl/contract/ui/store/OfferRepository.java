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

/** Store access of the offer presentations, parameterised SQL only. */
@Repository
public class OfferRepository {

    private static final String COLUMNS =
            "contract_negotiation_id, human_readable, hash, status, created_date, last_updated_date";

    private final JdbcClient jdbc;

    public OfferRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(ContractOffer offer) {
        jdbc.sql("insert into contract_offer (" + COLUMNS + ") values (:id, :html, :hash, :status, :created, :updated)")
                .param("id", offer.contractNegotiationId())
                .param("html", offer.humanReadable())
                .param("hash", offer.hash())
                .param("status", offer.status().name())
                .param("created", Timestamp.from(offer.createdDate()))
                .param("updated", Timestamp.from(offer.lastUpdatedDate()))
                .update();
    }

    public Optional<ContractOffer> find(String contractNegotiationId) {
        return jdbc.sql("select " + COLUMNS + " from contract_offer where contract_negotiation_id = :id")
                .param("id", contractNegotiationId)
                .query(OfferRepository::map)
                .optional();
    }

    public List<ContractOffer> page(int page, int size) {
        return jdbc.sql("select " + COLUMNS + " from contract_offer order by created_date desc, contract_negotiation_id"
                        + " limit :limit offset :offset")
                .param("limit", size)
                .param("offset", (long) page * size)
                .query(OfferRepository::map)
                .list();
    }

    public long count() {
        return jdbc.sql("select count(*) from contract_offer").query(Long.class).single();
    }

    /**
     * Changes the status only when the copy still has the expected one.
     *
     * @param contractNegotiationId offer
     * @param expected expected current status
     * @param next new status
     * @param now change time
     * @return true when changed
     */
    public boolean changeStatus(String contractNegotiationId, OfferStatus expected, OfferStatus next, Instant now) {
        return jdbc.sql("update contract_offer set status = :next, last_updated_date = :now"
                                + " where contract_negotiation_id = :id and status = :expected")
                        .param("next", next.name())
                        .param("now", Timestamp.from(now))
                        .param("id", contractNegotiationId)
                        .param("expected", expected.name())
                        .update()
                == 1;
    }

    /**
     * Offers the timeout ends (D15), oldest first, after a keyset position.
     *
     * @param createdBefore created at or before
     * @param afterCreated keyset created date
     * @param afterId keyset id
     * @param limit page size
     * @return offers
     */
    public List<ContractOffer> timeoutCandidates(
            Instant createdBefore, Instant afterCreated, String afterId, int limit) {
        return jdbc.sql("select " + COLUMNS
                        + " from contract_offer where status = 'CREATED' and created_date <= :before"
                        + " and (created_date, contract_negotiation_id) > (:afterCreated, :afterId)"
                        + " order by created_date, contract_negotiation_id limit :limit")
                .param("before", Timestamp.from(createdBefore))
                .param("afterCreated", Timestamp.from(afterCreated))
                .param("afterId", afterId)
                .param("limit", limit)
                .query(OfferRepository::map)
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
