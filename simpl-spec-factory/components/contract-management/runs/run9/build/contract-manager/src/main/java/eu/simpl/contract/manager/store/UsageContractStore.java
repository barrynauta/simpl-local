package eu.simpl.contract.manager.store;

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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Store access for usage contracts, with parameterised SQL only (OWASP-04) and an optimistic version check. */
@Repository
public class UsageContractStore {

    private static final String COLUMNS =
            "contract_negotiation_id, side, contract_agreement_id, contract_definition_id,"
                    + " contract_offer_id, asset_id, provider_id, consumer_id, resource_name, provider_name, consumer_name,"
                    + " human_readable, offer_hash, establishment_status, lifecycle_status, process_status, offer_status,"
                    + " expiration_date, consumer_signature_date, provider_signature_date, validation_result,"
                    + " rejection_reason, validation_detail, validated_at, last_request_action, last_request_reason,"
                    + " last_request_by, last_request_date, consumer_vc, provider_vc, received_vc, decision_started_at,"
                    + " version, created_date, last_updated_date";

    private final JdbcClient jdbc;

    public UsageContractStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UsageContract> find(String contractNegotiationId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract WHERE contract_negotiation_id = ?")
                .param(contractNegotiationId)
                .query(UsageContractStore::map)
                .optional();
    }

    public Optional<UsageContract> findByAgreement(String contractAgreementId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract WHERE contract_agreement_id = ?")
                .param(contractAgreementId.toLowerCase(java.util.Locale.ROOT))
                .query(UsageContractStore::map)
                .optional();
    }

    public void insert(UsageContract c) {
        jdbc.sql("INSERT INTO usage_contract (" + COLUMNS + ") VALUES (" + "?, ".repeat(34) + "?)")
                .params(values(c, c.version))
                .update();
    }

    /** @throws ConcurrentChangeException when the record changed since it was read */
    public void update(UsageContract c) {
        List<Object> values = values(c, c.version + 1);
        values.add(c.contractNegotiationId);
        values.add(c.version);
        String set = String.join(" = ?, ", COLUMNS.split(",\\s*")) + " = ?";
        int rows = jdbc.sql("UPDATE usage_contract SET " + set + " WHERE contract_negotiation_id = ? AND version = ?")
                .params(values)
                .update();
        if (rows != 1) {
            throw new ConcurrentChangeException(c.contractNegotiationId);
        }
        c.version = c.version + 1;
    }

    /** Active usage contracts (D11) for the Consumer and resource, other than the given negotiation. */
    public List<UsageContract> findActive(
            String consumerId,
            String assetId,
            String excludeNegotiationId,
            String contractAgreementId,
            String contractDefinitionId,
            String providerId) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM usage_contract WHERE consumer_id = ?"
                + " AND asset_id = ? AND contract_negotiation_id <> ? AND establishment_status = 'FINALIZED'"
                + " AND lifecycle_status IN ('ACTIVE', 'SUSPENDED')");
        List<Object> params = new ArrayList<>(List.of(consumerId, assetId, excludeNegotiationId));
        addFilter(sql, params, "contract_agreement_id", lower(contractAgreementId));
        addFilter(sql, params, "contract_definition_id", contractDefinitionId);
        addFilter(sql, params, "provider_id", providerId);
        sql.append(" ORDER BY created_date");
        return jdbc.sql(sql.toString())
                .params(params)
                .query(UsageContractStore::map)
                .list();
    }

    /** Another usage contract that blocks Provider signing (D47): active, or signed by the Provider and not yet final. */
    public boolean existsBlocking(String consumerId, String assetId, String excludeNegotiationId) {
        return jdbc.sql("SELECT count(*) FROM usage_contract WHERE consumer_id = ? AND asset_id = ?"
                                + " AND contract_negotiation_id <> ? AND ((establishment_status = 'FINALIZED'"
                                + " AND lifecycle_status IN ('ACTIVE', 'SUSPENDED')) OR (establishment_status = 'FINALIZING'"
                                + " AND provider_signature_date IS NOT NULL))")
                        .params(consumerId, assetId, excludeNegotiationId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    public Page<UsageContract> list(UsageContractFilter f, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        addFilter(where, params, "contract_negotiation_id", f.contractNegotiationId());
        addContains(where, params, "resource_name", f.resourceName());
        addContains(where, params, "provider_name", f.providerName());
        addFilter(
                where,
                params,
                "lifecycle_status",
                f.lifecycleStatus() == null ? null : f.lifecycleStatus().name());
        addFilter(
                where,
                params,
                "process_status",
                f.processStatus() == null ? null : f.processStatus().name());
        long total = jdbc.sql("SELECT count(*) FROM usage_contract" + where)
                .params(params)
                .query(Long.class)
                .single();
        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(size);
        pageParams.add((long) page * size);
        List<UsageContract> items = jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract" + where
                        + " ORDER BY last_updated_date DESC, contract_negotiation_id LIMIT ? OFFSET ?")
                .params(pageParams)
                .query(UsageContractStore::map)
                .list();
        return new Page<>(items, page, size, total);
    }

    /** Provider-side active usage contracts for billing (D46), sorted by contractAgreementId. */
    public Page<UsageContract> listActiveForBilling(
            String contractDefinitionId, String assetId, String providerId, String consumerId, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE side = 'PROVIDER' AND establishment_status = 'FINALIZED'"
                + " AND lifecycle_status IN ('ACTIVE', 'SUSPENDED') AND contract_agreement_id IS NOT NULL");
        List<Object> params = new ArrayList<>();
        addFilter(where, params, "contract_definition_id", contractDefinitionId);
        addFilter(where, params, "asset_id", assetId);
        addFilter(where, params, "provider_id", providerId);
        addFilter(where, params, "consumer_id", consumerId);
        long total = jdbc.sql("SELECT count(*) FROM usage_contract" + where)
                .params(params)
                .query(Long.class)
                .single();
        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(size);
        pageParams.add((long) page * size);
        List<UsageContract> items = jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract" + where
                        + " ORDER BY contract_agreement_id LIMIT ? OFFSET ?")
                .params(pageParams)
                .query(UsageContractStore::map)
                .list();
        return new Page<>(items, page, size, total);
    }

    /** Count per establishment status, every status present with 0 when none (D24). */
    public Map<EstablishmentStatus, Long> countByEstablishmentStatus() {
        Map<EstablishmentStatus, Long> counts = new EnumMap<>(EstablishmentStatus.class);
        for (EstablishmentStatus status : EstablishmentStatus.values()) {
            counts.put(status, 0L);
        }
        jdbc.sql("SELECT establishment_status, count(*) AS n FROM usage_contract GROUP BY establishment_status")
                .query((rs, row) -> Map.entry(rs.getString(1), rs.getLong(2)))
                .list()
                .forEach(e -> counts.put(EstablishmentStatus.valueOf(e.getKey()), e.getValue()));
        return counts;
    }

    /**
     * One page of records that did not change since the cut-off and wait for the establishment timeout
     * (D41), after the given cursor, so a round reaches every record.
     */
    public List<UsageContract> findStalled(Instant cutoff, Instant afterUpdated, String afterId, int limit) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract WHERE last_updated_date <= ?"
                        + " AND ((side = 'PROVIDER' AND establishment_status IN ('INITIATED', 'CREATED', 'FINALIZING'))"
                        + " OR (side = 'CONSUMER' AND establishment_status = 'FINALIZING'))"
                        + " AND (last_updated_date, contract_negotiation_id) > (?, ?)"
                        + " ORDER BY last_updated_date, contract_negotiation_id LIMIT ?")
                .params(ts(cutoff), ts(afterUpdated), afterId, limit)
                .query(UsageContractStore::map)
                .list();
    }

    private static void addFilter(StringBuilder sql, List<Object> params, String column, String value) {
        if (value != null) {
            sql.append(" AND ").append(column).append(" = ?");
            params.add(value);
        }
    }

    private static void addContains(StringBuilder sql, List<Object> params, String column, String value) {
        if (value != null) {
            sql.append(" AND lower(").append(column).append(") LIKE ? ESCAPE '\\'");
            String escaped = value.toLowerCase(java.util.Locale.ROOT)
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
            params.add("%" + escaped + "%");
        }
    }

    private static String lower(String value) {
        return value == null ? null : value.toLowerCase(java.util.Locale.ROOT);
    }

    private static List<Object> values(UsageContract c, long version) {
        List<Object> list = new ArrayList<>();
        list.add(c.contractNegotiationId);
        list.add(c.side.name());
        list.add(lower(c.contractAgreementId));
        list.add(c.contractDefinitionId);
        list.add(c.contractOfferId);
        list.add(c.assetId);
        list.add(c.providerId);
        list.add(c.consumerId);
        list.add(c.resourceName);
        list.add(c.providerName);
        list.add(c.consumerName);
        list.add(c.humanReadable);
        list.add(c.offerHash);
        list.add(c.establishmentStatus.name());
        list.add(c.lifecycleStatus.name());
        list.add(c.processStatus.name());
        list.add(name(c.offerStatus));
        list.add(ts(c.expirationDate));
        list.add(ts(c.consumerSignatureDate));
        list.add(ts(c.providerSignatureDate));
        list.add(name(c.validationResult));
        list.add(name(c.rejectionReason));
        list.add(c.validationDetail);
        list.add(ts(c.validatedAt));
        list.add(name(c.lastRequestAction));
        list.add(c.lastRequestReason);
        list.add(name(c.lastRequestBy));
        list.add(ts(c.lastRequestDate));
        list.add(c.consumerVc);
        list.add(c.providerVc);
        list.add(c.receivedVc);
        list.add(ts(c.decisionStartedAt));
        list.add(version);
        list.add(ts(c.createdDate));
        list.add(ts(c.lastUpdatedDate));
        return list;
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    static Timestamp ts(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toInstant();
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, String value) {
        return value == null ? null : Enum.valueOf(type, value);
    }

    static UsageContract map(ResultSet rs, int row) throws SQLException {
        UsageContract c = new UsageContract();
        c.contractNegotiationId = rs.getString("contract_negotiation_id");
        c.side = Side.valueOf(rs.getString("side"));
        c.contractAgreementId = rs.getString("contract_agreement_id");
        c.contractDefinitionId = rs.getString("contract_definition_id");
        c.contractOfferId = rs.getString("contract_offer_id");
        c.assetId = rs.getString("asset_id");
        c.providerId = rs.getString("provider_id");
        c.consumerId = rs.getString("consumer_id");
        c.resourceName = rs.getString("resource_name");
        c.providerName = rs.getString("provider_name");
        c.consumerName = rs.getString("consumer_name");
        c.humanReadable = rs.getString("human_readable");
        c.offerHash = rs.getString("offer_hash");
        c.establishmentStatus = EstablishmentStatus.valueOf(rs.getString("establishment_status"));
        c.lifecycleStatus = LifecycleStatus.valueOf(rs.getString("lifecycle_status"));
        c.processStatus = ProcessStatus.valueOf(rs.getString("process_status"));
        c.offerStatus = enumOf(OfferStatus.class, rs.getString("offer_status"));
        c.expirationDate = instant(rs, "expiration_date");
        c.consumerSignatureDate = instant(rs, "consumer_signature_date");
        c.providerSignatureDate = instant(rs, "provider_signature_date");
        c.validationResult = enumOf(ValidationResult.class, rs.getString("validation_result"));
        c.rejectionReason = enumOf(RejectionReason.class, rs.getString("rejection_reason"));
        c.validationDetail = rs.getString("validation_detail");
        c.validatedAt = instant(rs, "validated_at");
        c.lastRequestAction = enumOf(LifecycleAction.class, rs.getString("last_request_action"));
        c.lastRequestReason = rs.getString("last_request_reason");
        c.lastRequestBy = enumOf(RequestedBy.class, rs.getString("last_request_by"));
        c.lastRequestDate = instant(rs, "last_request_date");
        c.consumerVc = rs.getString("consumer_vc");
        c.providerVc = rs.getString("provider_vc");
        c.receivedVc = rs.getString("received_vc");
        c.decisionStartedAt = instant(rs, "decision_started_at");
        c.version = rs.getLong("version");
        c.createdDate = instant(rs, "created_date");
        c.lastUpdatedDate = instant(rs, "last_updated_date");
        return c;
    }
}
