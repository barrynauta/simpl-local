package eu.simpl.contract.manager.store;

import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.LifecycleAction;
import eu.simpl.contract.manager.domain.Enums.LifecycleStatus;
import eu.simpl.contract.manager.domain.Enums.OfferStatus;
import eu.simpl.contract.manager.domain.Enums.ProcessStatus;
import eu.simpl.contract.manager.domain.Enums.RequestedBy;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.Enums.ValidationResult;
import eu.simpl.contract.manager.domain.UsageContract;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Store access for usage contracts (plain SQL over Spring JdbcClient). */
@Repository
public class ContractStore {
    private static final String COLUMNS =
            "contract_negotiation_id, side, contract_agreement_id, contract_definition_id,"
                    + " contract_offer_id, asset_id, provider_id, consumer_id, resource_name, provider_name, consumer_name,"
                    + " human_readable, offer_hash, establishment_status, lifecycle_status, process_status, offer_status,"
                    + " expiration_date, consumer_signature_date, provider_signature_date, validation_result, rejection_reason,"
                    + " validation_detail, validated_at, last_request_action, last_request_reason, last_request_by,"
                    + " last_request_date, consumer_credential, provider_credential, received_credential, decision_started_at,"
                    + " version, created_date, last_updated_date";
    private final JdbcClient jdbc;

    public ContractStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UsageContract> find(String contractNegotiationId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract WHERE contract_negotiation_id = :id")
                .param("id", contractNegotiationId)
                .query(ContractStore::map)
                .optional();
    }

    /** By agreement id; when both sides exist on this instance the Provider side wins. */
    public Optional<UsageContract> findByAgreement(String contractAgreementId) {
        return jdbc.sql("SELECT " + COLUMNS
                        + " FROM usage_contract WHERE contract_agreement_id = :id ORDER BY side DESC LIMIT 1")
                .param("id", contractAgreementId)
                .query(ContractStore::map)
                .optional();
    }

    public boolean agreementTaken(String contractAgreementId) {
        return jdbc.sql("SELECT count(*) FROM usage_contract WHERE contract_agreement_id = :id")
                        .param("id", contractAgreementId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    public void insert(UsageContract c) {
        jdbc.sql("INSERT INTO usage_contract (" + COLUMNS + ") VALUES (:contractNegotiationId, :side,"
                        + " :contractAgreementId, :contractDefinitionId, :contractOfferId, :assetId, :providerId,"
                        + " :consumerId, :resourceName, :providerName, :consumerName, :humanReadable, :offerHash,"
                        + " :establishmentStatus, :lifecycleStatus, :processStatus, :offerStatus, :expirationDate,"
                        + " :consumerSignatureDate, :providerSignatureDate, :validationResult, :rejectionReason,"
                        + " :validationDetail, :validatedAt, :lastRequestAction, :lastRequestReason, :lastRequestBy,"
                        + " :lastRequestDate, :consumerCredential, :providerCredential, :receivedCredential,"
                        + " :decisionStartedAt, 0, :createdDate, :lastUpdatedDate)")
                .params(params(c))
                .update();
        c.version = 0;
    }

    /** Updates with an optimistic version check; false when the record changed meanwhile. */
    public boolean update(UsageContract c) {
        int n = jdbc.sql("UPDATE usage_contract SET side = :side, contract_agreement_id = :contractAgreementId,"
                        + " contract_definition_id = :contractDefinitionId, contract_offer_id = :contractOfferId,"
                        + " asset_id = :assetId, provider_id = :providerId, consumer_id = :consumerId,"
                        + " resource_name = :resourceName, provider_name = :providerName, consumer_name = :consumerName,"
                        + " human_readable = :humanReadable, offer_hash = :offerHash,"
                        + " establishment_status = :establishmentStatus, lifecycle_status = :lifecycleStatus,"
                        + " process_status = :processStatus, offer_status = :offerStatus,"
                        + " expiration_date = :expirationDate, consumer_signature_date = :consumerSignatureDate,"
                        + " provider_signature_date = :providerSignatureDate, validation_result = :validationResult,"
                        + " rejection_reason = :rejectionReason, validation_detail = :validationDetail,"
                        + " validated_at = :validatedAt, last_request_action = :lastRequestAction,"
                        + " last_request_reason = :lastRequestReason, last_request_by = :lastRequestBy,"
                        + " last_request_date = :lastRequestDate, consumer_credential = :consumerCredential,"
                        + " provider_credential = :providerCredential, received_credential = :receivedCredential,"
                        + " decision_started_at = :decisionStartedAt, version = version + 1,"
                        + " last_updated_date = :lastUpdatedDate"
                        + " WHERE contract_negotiation_id = :contractNegotiationId AND version = :version")
                .params(params(c))
                .param("version", c.version)
                .update();
        if (n == 1) {
            c.version++;
        }
        return n == 1;
    }

    /** An active usage contract (D11) for the Consumer and resource, other than the given negotiation. */
    public Optional<UsageContract> findActive(
            String consumerId, String assetId, String excludeId, Map<String, String> extra) {
        StringBuilder sql =
                new StringBuilder("SELECT " + COLUMNS + " FROM usage_contract WHERE consumer_id = :consumerId"
                        + " AND asset_id = :assetId AND contract_negotiation_id <> :exclude AND establishment_status = 'FINALIZED'"
                        + " AND lifecycle_status IN ('ACTIVE', 'SUSPENDED')");
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("consumerId", consumerId);
        p.put("assetId", assetId);
        p.put("exclude", excludeId);
        addFilters(sql, p, extra);
        sql.append(" ORDER BY last_updated_date DESC LIMIT 1");
        return jdbc.sql(sql.toString()).params(p).query(ContractStore::map).optional();
    }

    /** D47: another usage contract for the same Consumer and resource that is active or signed by the Provider. */
    public boolean otherActiveOrSigned(String consumerId, String assetId, String excludeId) {
        return jdbc.sql("SELECT count(*) FROM usage_contract WHERE consumer_id = :c AND asset_id = :a"
                                + " AND contract_negotiation_id <> :x AND ((establishment_status = 'FINALIZED'"
                                + " AND lifecycle_status IN ('ACTIVE', 'SUSPENDED')) OR (establishment_status = 'FINALIZING'"
                                + " AND provider_signature_date IS NOT NULL))")
                        .param("c", consumerId)
                        .param("a", assetId)
                        .param("x", excludeId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    /** Billing read (D46): Provider-side active usage contracts, by contractAgreementId ascending. */
    public Page<UsageContract> searchActive(Map<String, String> filters, int page, int size) {
        StringBuilder where = new StringBuilder(" FROM usage_contract WHERE side = 'PROVIDER'"
                + " AND establishment_status = 'FINALIZED' AND lifecycle_status IN ('ACTIVE', 'SUSPENDED')");
        Map<String, Object> p = new LinkedHashMap<>();
        addFilters(where, p, filters);
        return page(
                where.toString(), " ORDER BY contract_agreement_id ASC, contract_negotiation_id ASC", p, page, size);
    }

    /** The overview of D21. */
    public Page<UsageContract> list(ListFilter f, int page, int size) {
        StringBuilder where = new StringBuilder(" FROM usage_contract WHERE 1 = 1");
        Map<String, Object> p = new LinkedHashMap<>();
        if (f.contractNegotiationId() != null) {
            where.append(" AND contract_negotiation_id = :cn");
            p.put("cn", f.contractNegotiationId());
        }
        if (f.resourceName() != null) {
            where.append(" AND strpos(lower(resource_name), lower(:rn)) > 0");
            p.put("rn", f.resourceName());
        }
        if (f.providerName() != null) {
            where.append(" AND strpos(lower(provider_name), lower(:pn)) > 0");
            p.put("pn", f.providerName());
        }
        if (f.lifecycleStatus() != null) {
            where.append(" AND lifecycle_status = :ls");
            p.put("ls", f.lifecycleStatus().name());
        }
        if (f.processStatus() != null) {
            where.append(" AND process_status = :ps");
            p.put("ps", f.processStatus().name());
        }
        return page(where.toString(), " ORDER BY last_updated_date DESC, contract_negotiation_id ASC", p, page, size);
    }

    /** Filters of the overview. */
    public record ListFilter(
            String contractNegotiationId,
            String resourceName,
            String providerName,
            LifecycleStatus lifecycleStatus,
            ProcessStatus processStatus) {}

    /** One page of results. */
    public record Page<T>(List<T> items, int page, int size, long totalItems) {}

    private Page<UsageContract> page(String where, String order, Map<String, Object> p, int page, int size) {
        long total =
                jdbc.sql("SELECT count(*)" + where).params(p).query(Long.class).single();
        Map<String, Object> q = new LinkedHashMap<>(p);
        q.put("limit", size);
        q.put("offset", (long) page * size);
        List<UsageContract> items = jdbc.sql("SELECT " + COLUMNS + where + order + " LIMIT :limit OFFSET :offset")
                .params(q)
                .query(ContractStore::map)
                .list();
        return new Page<>(items, page, size, total);
    }

    private static void addFilters(StringBuilder sql, Map<String, Object> p, Map<String, String> filters) {
        Map<String, String> columns = Map.of(
                "contractAgreementId", "contract_agreement_id",
                "contractDefinitionId", "contract_definition_id",
                "assetId", "asset_id",
                "providerId", "provider_id",
                "consumerId", "consumer_id");
        for (Map.Entry<String, String> e : filters.entrySet()) {
            String column = columns.get(e.getKey());
            if (column != null && e.getValue() != null) {
                sql.append(" AND ").append(column).append(" = :f_").append(e.getKey());
                p.put("f_" + e.getKey(), e.getValue());
            }
        }
    }

    /** Counts by establishment status (D24), zero for absent values. */
    public Map<EstablishmentStatus, Long> countByEstablishment() {
        Map<EstablishmentStatus, Long> out = new LinkedHashMap<>();
        for (EstablishmentStatus s : EstablishmentStatus.values()) {
            out.put(s, 0L);
        }
        jdbc.sql("SELECT establishment_status, count(*) AS n FROM usage_contract GROUP BY establishment_status")
                .query((rs, i) -> Map.entry(rs.getString(1), rs.getLong(2)))
                .list()
                .forEach(e -> out.put(EstablishmentStatus.valueOf(e.getKey()), e.getValue()));
        return out;
    }

    /**
     * Records the establishment timeout of D41 applies to, oldest first, after the given key (keyset paging, so a
     * record that keeps failing never hides the ones behind it).
     */
    public List<UsageContract> establishmentTimedOut(Instant before, Instant afterDate, String afterId, int limit) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM usage_contract WHERE last_updated_date <= :before"
                        + " AND ((side = 'PROVIDER' AND establishment_status IN ('INITIATED', 'CREATED', 'FINALIZING'))"
                        + " OR (side = 'CONSUMER' AND establishment_status = 'FINALIZING'))"
                        + " AND (last_updated_date, contract_negotiation_id) > (:afterDate, :afterId)"
                        + " ORDER BY last_updated_date, contract_negotiation_id LIMIT :limit")
                .param("before", ts(before))
                .param("afterDate", ts(afterDate))
                .param("afterId", afterId)
                .param("limit", limit)
                .query(ContractStore::map)
                .list();
    }

    /** Records an inbound lifecycle messageId; false when it was seen before (MSV-04). */
    public boolean rememberMessage(String messageId, String contractNegotiationId, Instant now) {
        return jdbc.sql("INSERT INTO lifecycle_message (message_id, contract_negotiation_id, received_at)"
                                + " VALUES (:m, :c, :t) ON CONFLICT (message_id) DO NOTHING")
                        .param("m", messageId)
                        .param("c", contractNegotiationId)
                        .param("t", ts(now))
                        .update()
                == 1;
    }

    public boolean messageSeen(String messageId) {
        return jdbc.sql("SELECT count(*) FROM lifecycle_message WHERE message_id = :m")
                        .param("m", messageId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    static Map<String, Object> params(UsageContract c) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("contractNegotiationId", c.contractNegotiationId);
        p.put("side", name(c.side));
        p.put("contractAgreementId", c.contractAgreementId);
        p.put("contractDefinitionId", c.contractDefinitionId);
        p.put("contractOfferId", c.contractOfferId);
        p.put("assetId", c.assetId);
        p.put("providerId", c.providerId);
        p.put("consumerId", c.consumerId);
        p.put("resourceName", c.resourceName);
        p.put("providerName", c.providerName);
        p.put("consumerName", c.consumerName);
        p.put("humanReadable", c.humanReadable);
        p.put("offerHash", c.offerHash);
        p.put("establishmentStatus", name(c.establishmentStatus));
        p.put("lifecycleStatus", name(c.lifecycleStatus));
        p.put("processStatus", name(c.processStatus));
        p.put("offerStatus", name(c.offerStatus));
        p.put("expirationDate", ts(c.expirationDate));
        p.put("consumerSignatureDate", ts(c.consumerSignatureDate));
        p.put("providerSignatureDate", ts(c.providerSignatureDate));
        p.put("validationResult", name(c.validationResult));
        p.put("rejectionReason", c.rejectionReason);
        p.put("validationDetail", c.validationDetail);
        p.put("validatedAt", ts(c.validatedAt));
        p.put("lastRequestAction", name(c.lastRequestAction));
        p.put("lastRequestReason", c.lastRequestReason);
        p.put("lastRequestBy", name(c.lastRequestBy));
        p.put("lastRequestDate", ts(c.lastRequestDate));
        p.put("consumerCredential", c.consumerCredential);
        p.put("providerCredential", c.providerCredential);
        p.put("receivedCredential", c.receivedCredential);
        p.put("decisionStartedAt", ts(c.decisionStartedAt));
        p.put("createdDate", ts(c.createdDate));
        p.put("lastUpdatedDate", ts(c.lastUpdatedDate));
        return p;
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
        c.offerStatus = value(OfferStatus.class, rs.getString("offer_status"));
        c.expirationDate = instant(rs, "expiration_date");
        c.consumerSignatureDate = instant(rs, "consumer_signature_date");
        c.providerSignatureDate = instant(rs, "provider_signature_date");
        c.validationResult = value(ValidationResult.class, rs.getString("validation_result"));
        c.rejectionReason = rs.getString("rejection_reason");
        c.validationDetail = rs.getString("validation_detail");
        c.validatedAt = instant(rs, "validated_at");
        c.lastRequestAction = value(LifecycleAction.class, rs.getString("last_request_action"));
        c.lastRequestReason = rs.getString("last_request_reason");
        c.lastRequestBy = value(RequestedBy.class, rs.getString("last_request_by"));
        c.lastRequestDate = instant(rs, "last_request_date");
        c.consumerCredential = rs.getString("consumer_credential");
        c.providerCredential = rs.getString("provider_credential");
        c.receivedCredential = rs.getString("received_credential");
        c.decisionStartedAt = instant(rs, "decision_started_at");
        c.version = rs.getLong("version");
        c.createdDate = instant(rs, "created_date");
        c.lastUpdatedDate = instant(rs, "last_updated_date");
        return c;
    }

    static <E extends Enum<E>> E value(Class<E> type, String s) {
        return s == null ? null : Enum.valueOf(type, s);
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
}
