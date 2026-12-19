package eu.simpl.contract.manager.persistence;

import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.LifecycleAction;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.OfferStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.RequestedBy;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Store access for the usage contract aggregate (CODE-47); updates use an optimistic version check (D42). */
@Repository
public class UsageContractRepository {

    static final String COLUMNS = "contract_negotiation_id, side, contract_agreement_id, contract_definition_id,"
            + " contract_offer_id, asset_id, provider_id, consumer_id, resource_name, provider_name, consumer_name,"
            + " human_readable, hash, establishment_status, lifecycle_status, process_status, offer_status,"
            + " consumer_signature_date, provider_signature_date, expiration_date, validation_result,"
            + " rejection_reason, validation_detail, validated_at, last_request_action, last_request_reason,"
            + " last_request_by, last_request_date, consumer_credential, provider_credential, decision_started_at,"
            + " version, created_date, last_updated_date";
    private static final String ACTIVE =
            "establishment_status = 'FINALIZED'" + " AND lifecycle_status IN ('ACTIVE', 'SUSPENDED')";

    private final JdbcClient jdbc;

    public UsageContractRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UsageContract> find(String negotiationId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract WHERE contract_negotiation_id = ?")
                .param(negotiationId)
                .query(UsageContractRepository::map)
                .optional();
    }

    /** Records with this agreement id, Provider side first (D2). */
    public List<UsageContract> findByAgreement(String agreementId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract WHERE contract_agreement_id = ?"
                        + " ORDER BY CASE side WHEN 'PROVIDER' THEN 0 ELSE 1 END")
                .param(agreementId)
                .query(UsageContractRepository::map)
                .list();
    }

    public boolean providerAgreementTaken(String agreementId, String exceptNegotiationId) {
        return jdbc.sql("SELECT count(*) FROM usage_contract WHERE side = 'PROVIDER' AND contract_agreement_id = ?"
                                + " AND contract_negotiation_id <> ?")
                        .params(agreementId, exceptNegotiationId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    /** Inserts the record unless its contractNegotiationId exists; false when it existed (D2, D12). */
    public boolean insertIfAbsent(UsageContract c) {
        return jdbc.sql("INSERT INTO usage_contract (" + COLUMNS + ") VALUES ("
                                + "?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,"
                                + " ?, ?, ?, ?) ON CONFLICT (contract_negotiation_id) DO NOTHING")
                        .params(values(c))
                        .update()
                == 1;
    }

    /** Writes the record when nobody changed it since it was read; false when the version moved on. */
    public boolean update(UsageContract c) {
        List<Object> params = new ArrayList<>(values(c).subList(1, 31));
        params.add(c.getVersion() + 1);
        params.add(ts(c.getCreatedDate()));
        params.add(ts(c.getLastUpdatedDate()));
        params.add(c.getContractNegotiationId());
        params.add(c.getVersion());
        int rows = jdbc.sql("UPDATE usage_contract SET side = ?, contract_agreement_id = ?, contract_definition_id = ?,"
                        + " contract_offer_id = ?, asset_id = ?, provider_id = ?, consumer_id = ?, resource_name = ?,"
                        + " provider_name = ?, consumer_name = ?, human_readable = ?, hash = ?,"
                        + " establishment_status = ?, lifecycle_status = ?, process_status = ?, offer_status = ?,"
                        + " consumer_signature_date = ?, provider_signature_date = ?, expiration_date = ?,"
                        + " validation_result = ?, rejection_reason = ?, validation_detail = ?, validated_at = ?,"
                        + " last_request_action = ?, last_request_reason = ?, last_request_by = ?,"
                        + " last_request_date = ?, consumer_credential = ?, provider_credential = ?,"
                        + " decision_started_at = ?, version = ?, created_date = ?, last_updated_date = ?"
                        + " WHERE contract_negotiation_id = ? AND version = ?")
                .params(params)
                .update();
        if (rows == 1) {
            c.setVersion(c.getVersion() + 1);
        }
        return rows == 1;
    }

    /** An active usage contract (D11) for the Consumer and resource on another negotiation, with extra filters. */
    public Optional<UsageContract> findActive(
            String consumerId, String assetId, String exceptNegotiationId, Map<String, String> extraFilters) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM usage_contract WHERE " + ACTIVE
                + " AND consumer_id = ? AND asset_id = ? AND contract_negotiation_id <> ?");
        List<Object> params = new ArrayList<>(List.of(consumerId, assetId, exceptNegotiationId));
        extraFilters.forEach((column, value) -> {
            sql.append(" AND ").append(column).append(" = ?");
            params.add(value);
        });
        sql.append(" ORDER BY last_updated_date DESC LIMIT 1");
        return jdbc.sql(sql.toString())
                .params(params)
                .query(UsageContractRepository::map)
                .optional();
    }

    /** The seventh validation check (D47): another active or Provider-signed usage contract. */
    public boolean otherActiveOrSigned(String consumerId, String assetId, String exceptNegotiationId) {
        return jdbc.sql("SELECT count(*) FROM usage_contract WHERE consumer_id = ? AND asset_id = ?"
                                + " AND contract_negotiation_id <> ? AND ((" + ACTIVE + ")"
                                + " OR (establishment_status = 'FINALIZING' AND provider_signature_date IS NOT NULL))")
                        .params(consumerId, assetId, exceptNegotiationId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    public List<UsageContract> list(UsageContractFilter filter, int limit, long offset) {
        List<Object> params = new ArrayList<>();
        String where = filter.where(params);
        params.add(limit);
        params.add(offset);
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract" + where
                        + " ORDER BY last_updated_date DESC, contract_negotiation_id LIMIT ? OFFSET ?")
                .params(params)
                .query(UsageContractRepository::map)
                .list();
    }

    public long count(UsageContractFilter filter) {
        List<Object> params = new ArrayList<>();
        String where = filter.where(params);
        return jdbc.sql("SELECT count(*) FROM usage_contract" + where)
                .params(params)
                .query(Long.class)
                .single();
    }

    /** Provider-side active usage contracts for billing (D46), sorted by contractAgreementId. */
    public List<UsageContract> activeProvider(Map<String, String> filters, int limit, long offset) {
        List<Object> params = new ArrayList<>();
        String where = activeProviderWhere(filters, params);
        params.add(limit);
        params.add(offset);
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract" + where
                        + " ORDER BY contract_agreement_id, contract_negotiation_id LIMIT ? OFFSET ?")
                .params(params)
                .query(UsageContractRepository::map)
                .list();
    }

    public long countActiveProvider(Map<String, String> filters) {
        List<Object> params = new ArrayList<>();
        return jdbc.sql("SELECT count(*) FROM usage_contract" + activeProviderWhere(filters, params))
                .params(params)
                .query(Long.class)
                .single();
    }

    public Map<EstablishmentStatus, Long> countByEstablishment() {
        Map<EstablishmentStatus, Long> counts = new LinkedHashMap<>();
        for (EstablishmentStatus s : EstablishmentStatus.values()) {
            counts.put(s, 0L);
        }
        jdbc.sql("SELECT establishment_status, count(*) AS n FROM usage_contract GROUP BY establishment_status")
                .query((rs, i) -> counts.put(EstablishmentStatus.valueOf(rs.getString(1)), rs.getLong(2)))
                .list();
        return counts;
    }

    /**
     * One page of records the establishment timeout may end (D41), ordered by lastUpdatedDate and id so that every
     * record gets its turn even when earlier ones keep failing.
     */
    public List<UsageContract> staleEstablishing(Instant olderThan, Instant afterDate, String afterId, int limit) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract WHERE last_updated_date <= ?"
                        + " AND ((side = 'PROVIDER' AND establishment_status IN ('INITIATED', 'CREATED', 'FINALIZING'))"
                        + " OR (side = 'CONSUMER' AND establishment_status = 'FINALIZING'))"
                        + " AND (last_updated_date, contract_negotiation_id) > (?, ?)"
                        + " ORDER BY last_updated_date, contract_negotiation_id LIMIT ?")
                .params(ts(olderThan), ts(afterDate), afterId, limit)
                .query(UsageContractRepository::map)
                .list();
    }

    private static String activeProviderWhere(Map<String, String> filters, List<Object> params) {
        StringBuilder where = new StringBuilder(" WHERE side = 'PROVIDER' AND " + ACTIVE);
        filters.forEach((column, value) -> {
            where.append(" AND ").append(column).append(" = ?");
            params.add(value);
        });
        return where.toString();
    }

    static List<Object> values(UsageContract c) {
        List<Object> v = new ArrayList<>();
        v.add(c.getContractNegotiationId());
        v.add(name(c.getSide()));
        v.add(c.getContractAgreementId());
        v.add(c.getContractDefinitionId());
        v.add(c.getContractOfferId());
        v.add(c.getAssetId());
        v.add(c.getProviderId());
        v.add(c.getConsumerId());
        v.add(c.getResourceName());
        v.add(c.getProviderName());
        v.add(c.getConsumerName());
        v.add(c.getHumanReadable());
        v.add(c.getHash());
        v.add(name(c.getEstablishmentStatus()));
        v.add(name(c.getLifecycleStatus()));
        v.add(name(c.getProcessStatus()));
        v.add(name(c.getOfferStatus()));
        v.add(ts(c.getConsumerSignatureDate()));
        v.add(ts(c.getProviderSignatureDate()));
        v.add(ts(c.getExpirationDate()));
        v.add(name(c.getValidationResult()));
        v.add(name(c.getRejectionReason()));
        v.add(c.getValidationDetail());
        v.add(ts(c.getValidatedAt()));
        v.add(name(c.getLastRequestAction()));
        v.add(c.getLastRequestReason());
        v.add(name(c.getLastRequestBy()));
        v.add(ts(c.getLastRequestDate()));
        v.add(c.getConsumerCredential());
        v.add(c.getProviderCredential());
        v.add(ts(c.getDecisionStartedAt()));
        v.add(c.getVersion());
        v.add(ts(c.getCreatedDate()));
        v.add(ts(c.getLastUpdatedDate()));
        return v;
    }

    static UsageContract map(ResultSet rs, int row) throws SQLException {
        UsageContract c = new UsageContract();
        c.setContractNegotiationId(rs.getString("contract_negotiation_id"));
        c.setSide(Side.valueOf(rs.getString("side")));
        c.setContractAgreementId(rs.getString("contract_agreement_id"));
        c.setContractDefinitionId(rs.getString("contract_definition_id"));
        c.setContractOfferId(rs.getString("contract_offer_id"));
        c.setAssetId(rs.getString("asset_id"));
        c.setProviderId(rs.getString("provider_id"));
        c.setConsumerId(rs.getString("consumer_id"));
        c.setResourceName(rs.getString("resource_name"));
        c.setProviderName(rs.getString("provider_name"));
        c.setConsumerName(rs.getString("consumer_name"));
        c.setHumanReadable(rs.getString("human_readable"));
        c.setHash(rs.getString("hash"));
        c.setEstablishmentStatus(EstablishmentStatus.valueOf(rs.getString("establishment_status")));
        c.setLifecycleStatus(LifecycleStatus.valueOf(rs.getString("lifecycle_status")));
        c.setProcessStatus(ProcessStatus.valueOf(rs.getString("process_status")));
        c.setOfferStatus(value(OfferStatus.class, rs.getString("offer_status")));
        c.setConsumerSignatureDate(instant(rs, "consumer_signature_date"));
        c.setProviderSignatureDate(instant(rs, "provider_signature_date"));
        c.setExpirationDate(instant(rs, "expiration_date"));
        c.setValidationResult(value(ValidationResult.class, rs.getString("validation_result")));
        c.setRejectionReason(value(RejectionReason.class, rs.getString("rejection_reason")));
        c.setValidationDetail(rs.getString("validation_detail"));
        c.setValidatedAt(instant(rs, "validated_at"));
        c.setLastRequestAction(value(LifecycleAction.class, rs.getString("last_request_action")));
        c.setLastRequestReason(rs.getString("last_request_reason"));
        c.setLastRequestBy(value(RequestedBy.class, rs.getString("last_request_by")));
        c.setLastRequestDate(instant(rs, "last_request_date"));
        c.setConsumerCredential(rs.getString("consumer_credential"));
        c.setProviderCredential(rs.getString("provider_credential"));
        c.setDecisionStartedAt(instant(rs, "decision_started_at"));
        c.setVersion(rs.getLong("version"));
        c.setCreatedDate(instant(rs, "created_date"));
        c.setLastUpdatedDate(instant(rs, "last_updated_date"));
        return c;
    }

    static String name(Enum<?> e) {
        return e == null ? null : e.name();
    }

    static Timestamp ts(Instant i) {
        return i == null ? null : Timestamp.from(i);
    }

    static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toInstant();
    }

    static <E extends Enum<E>> E value(Class<E> type, String text) {
        return text == null ? null : Enum.valueOf(type, text);
    }
}
