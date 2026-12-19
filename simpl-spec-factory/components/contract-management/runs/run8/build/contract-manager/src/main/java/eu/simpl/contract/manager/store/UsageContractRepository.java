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
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Store access of the usage contract aggregate, with parameterised SQL only (OWASP-04). */
@Repository
public class UsageContractRepository {

    private static final String COLUMNS =
            "contract_negotiation_id, side, contract_agreement_id, contract_definition_id,"
                    + " contract_offer_id, asset_id, provider_id, consumer_id, resource_name, provider_name, consumer_name,"
                    + " human_readable, offer_hash, establishment_status, lifecycle_status, process_status, offer_status,"
                    + " expiration_date, consumer_signature_date, provider_signature_date, validation_result, rejection_reason,"
                    + " validation_detail, validated_at, last_request_action, last_request_reason, last_request_by,"
                    + " last_request_date, consumer_credential, provider_credential, decision_started_at, version,"
                    + " created_date, last_updated_date";

    private static final String VALUES = ":contractNegotiationId, :side, :contractAgreementId, :contractDefinitionId,"
            + " :contractOfferId, :assetId, :providerId, :consumerId, :resourceName, :providerName, :consumerName,"
            + " :humanReadable, :offerHash, :establishmentStatus, :lifecycleStatus, :processStatus, :offerStatus,"
            + " :expirationDate, :consumerSignatureDate, :providerSignatureDate, :validationResult, :rejectionReason,"
            + " :validationDetail, :validatedAt, :lastRequestAction, :lastRequestReason, :lastRequestBy,"
            + " :lastRequestDate, :consumerCredential, :providerCredential, :decisionStartedAt, :version,"
            + " :createdDate, :lastUpdatedDate";

    private final JdbcClient jdbc;

    public UsageContractRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UsageContract> find(String contractNegotiationId) {
        return jdbc.sql("select " + COLUMNS + " from usage_contract where contract_negotiation_id = :id")
                .param("id", contractNegotiationId)
                .query(UsageContractRepository::map)
                .optional();
    }

    public Optional<UsageContract> findByAgreement(UUID contractAgreementId) {
        return jdbc.sql("select " + COLUMNS + " from usage_contract where contract_agreement_id = :id"
                        + " order by case when side = 'PROVIDER' then 0 else 1 end limit 1")
                .param("id", contractAgreementId)
                .query(UsageContractRepository::map)
                .optional();
    }

    /** Tells whether a Provider-side usage contract holds the agreement (D12). */
    public boolean agreementInUse(UUID contractAgreementId) {
        return jdbc.sql("select count(*) from usage_contract where contract_agreement_id = :id and side = 'PROVIDER'")
                        .param("id", contractAgreementId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    /**
     * Inserts a new usage contract.
     *
     * @param contract the new record
     */
    public void insert(UsageContract contract) {
        jdbc.sql("insert into usage_contract (" + COLUMNS + ") values (" + VALUES + ")")
                .paramSource(params(contract))
                .update();
    }

    /**
     * Updates a usage contract if nobody changed it since it was read (optimistic version check, D42).
     *
     * @param contract the changed record; its version is raised on success
     * @return false when another change came first
     */
    public boolean update(UsageContract contract) {
        Map<String, Object> params = params(contract);
        params.put("expectedVersion", contract.version);
        params.put("version", contract.version + 1);
        StringBuilder set = new StringBuilder();
        for (String column : COLUMNS.split(",")) {
            String name = column.trim();
            if (!name.equals("contract_negotiation_id") && !name.equals("created_date")) {
                set.append(set.isEmpty() ? "" : ", ")
                        .append(name)
                        .append(" = :")
                        .append(camel(name));
            }
        }
        int rows = jdbc.sql("update usage_contract set " + set
                        + " where contract_negotiation_id = :contractNegotiationId and version = :expectedVersion")
                .params(params)
                .update();
        if (rows == 1) {
            contract.version++;
        }
        return rows == 1;
    }

    /**
     * Finds an active usage contract (D11) for the Consumer and resource, other than the given negotiation.
     *
     * @param filter consumerId, assetId and optional extra filters
     * @param excludeId negotiation to leave out
     * @return the first match
     */
    public Optional<UsageContract> findActive(SearchFilter filter, String excludeId) {
        StringBuilder where = new StringBuilder(" where establishment_status = 'FINALIZED'"
                + " and lifecycle_status in ('ACTIVE', 'SUSPENDED') and contract_negotiation_id <> :exclude");
        Map<String, Object> params = filter.toWhere(where);
        params.put("exclude", excludeId);
        return jdbc.sql("select " + COLUMNS + " from usage_contract" + where + " order by created_date limit 1")
                .params(params)
                .query(UsageContractRepository::map)
                .optional();
    }

    /**
     * Tells whether another usage contract for the Consumer and resource is active or signed by the Provider (D47).
     *
     * @param consumerId Consumer
     * @param assetId resource
     * @param excludeId negotiation to leave out
     * @return true when one exists
     */
    public boolean otherActiveOrSigned(String consumerId, String assetId, String excludeId) {
        return jdbc.sql("select count(*) from usage_contract where consumer_id = :consumer and asset_id = :asset"
                                + " and contract_negotiation_id <> :exclude and ((establishment_status = 'FINALIZED'"
                                + " and lifecycle_status in ('ACTIVE', 'SUSPENDED')) or (establishment_status ="
                                + " 'FINALIZING' and provider_signature_date is not null))")
                        .param("consumer", consumerId)
                        .param("asset", assetId)
                        .param("exclude", excludeId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    /**
     * Pages through active Provider-side usage contracts for billing (D46), sorted by contractAgreementId.
     *
     * @param filter optional filters
     * @param page page from 0
     * @param size page size
     * @return the page
     */
    public Page<UsageContract> searchActiveProvider(SearchFilter filter, int page, int size) {
        StringBuilder where = new StringBuilder(" where side = 'PROVIDER' and establishment_status = 'FINALIZED'"
                + " and lifecycle_status in ('ACTIVE', 'SUSPENDED') and contract_agreement_id is not null");
        Map<String, Object> params = filter.toWhere(where);
        return page(where.toString(), params, "contract_agreement_id asc", page, size);
    }

    /**
     * Pages through usage contracts with the overview filters (D21), newest change first.
     *
     * @param filter overview filters
     * @param page page from 0
     * @param size page size
     * @return the page
     */
    public Page<UsageContract> list(ListFilter filter, int page, int size) {
        StringBuilder where = new StringBuilder(" where 1 = 1");
        Map<String, Object> params = filter.toWhere(where);
        return page(where.toString(), params, "last_updated_date desc, contract_negotiation_id", page, size);
    }

    private Page<UsageContract> page(String where, Map<String, Object> params, String order, int page, int size) {
        long total = jdbc.sql("select count(*) from usage_contract" + where)
                .params(params)
                .query(Long.class)
                .single();
        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", (long) page * size);
        List<UsageContract> items = jdbc.sql("select " + COLUMNS + " from usage_contract" + where + " order by " + order
                        + " limit :limit offset :offset")
                .params(pageParams)
                .query(UsageContractRepository::map)
                .list();
        return new Page<>(items, total);
    }

    /**
     * Counts usage contracts per establishment status (D24).
     *
     * @return a count for each of the five values, 0 when none
     */
    public Map<EstablishmentStatus, Long> countByEstablishment() {
        Map<EstablishmentStatus, Long> counts = new EnumMap<>(EstablishmentStatus.class);
        for (EstablishmentStatus status : EstablishmentStatus.values()) {
            counts.put(status, 0L);
        }
        jdbc.sql("select establishment_status, count(*) as n from usage_contract group by establishment_status")
                .query((rs, row) -> Map.entry(rs.getString(1), rs.getLong(2)))
                .list()
                .forEach(e -> counts.put(EstablishmentStatus.valueOf(e.getKey()), e.getValue()));
        return counts;
    }

    /**
     * Ids of records the establishment timeout ends (D41), after the given id, for keyset paging.
     *
     * @param before last update at or before this time
     * @param afterId keyset position
     * @param limit page size
     * @return ids
     */
    public List<String> establishmentTimeoutCandidates(Instant before, String afterId, int limit) {
        return jdbc.sql("select contract_negotiation_id from usage_contract where last_updated_date <= :before"
                        + " and contract_negotiation_id > :after and ((side = 'PROVIDER' and establishment_status in"
                        + " ('INITIATED', 'CREATED', 'FINALIZING')) or (side = 'CONSUMER' and establishment_status ="
                        + " 'FINALIZING')) order by contract_negotiation_id limit :limit")
                .param("before", Timestamp.from(before))
                .param("after", afterId)
                .param("limit", limit)
                .query(String.class)
                .list();
    }

    private static Map<String, Object> params(UsageContract c) {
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
        p.put("rejectionReason", name(c.rejectionReason));
        p.put("validationDetail", c.validationDetail);
        p.put("validatedAt", ts(c.validatedAt));
        p.put("lastRequestAction", name(c.lastRequestAction));
        p.put("lastRequestReason", c.lastRequestReason);
        p.put("lastRequestBy", name(c.lastRequestBy));
        p.put("lastRequestDate", ts(c.lastRequestDate));
        p.put("consumerCredential", c.consumerCredential);
        p.put("providerCredential", c.providerCredential);
        p.put("decisionStartedAt", ts(c.decisionStartedAt));
        p.put("version", c.version);
        p.put("createdDate", ts(c.createdDate));
        p.put("lastUpdatedDate", ts(c.lastUpdatedDate));
        return p;
    }

    static UsageContract map(ResultSet rs, int row) throws SQLException {
        UsageContract c = new UsageContract();
        c.contractNegotiationId = rs.getString("contract_negotiation_id");
        c.side = Side.valueOf(rs.getString("side"));
        c.contractAgreementId = rs.getObject("contract_agreement_id", UUID.class);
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
        c.offerStatus = value(rs.getString("offer_status"), OfferStatus::valueOf);
        c.expirationDate = instant(rs, "expiration_date");
        c.consumerSignatureDate = instant(rs, "consumer_signature_date");
        c.providerSignatureDate = instant(rs, "provider_signature_date");
        c.validationResult = value(rs.getString("validation_result"), ValidationResult::valueOf);
        c.rejectionReason = value(rs.getString("rejection_reason"), RejectionReason::valueOf);
        c.validationDetail = rs.getString("validation_detail");
        c.validatedAt = instant(rs, "validated_at");
        c.lastRequestAction = value(rs.getString("last_request_action"), LifecycleAction::valueOf);
        c.lastRequestReason = rs.getString("last_request_reason");
        c.lastRequestBy = value(rs.getString("last_request_by"), RequestedBy::valueOf);
        c.lastRequestDate = instant(rs, "last_request_date");
        c.consumerCredential = rs.getString("consumer_credential");
        c.providerCredential = rs.getString("provider_credential");
        c.decisionStartedAt = instant(rs, "decision_started_at");
        c.version = rs.getLong("version");
        c.createdDate = instant(rs, "created_date");
        c.lastUpdatedDate = instant(rs, "last_updated_date");
        return c;
    }

    private static <T> T value(String text, Function<String, T> parse) {
        return text == null ? null : parse.apply(text);
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts == null ? null : ts.toInstant();
    }

    private static Timestamp ts(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    static String camel(String column) {
        StringBuilder out = new StringBuilder();
        boolean upper = false;
        for (char ch : column.toCharArray()) {
            if (ch == '_') {
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(ch) : ch);
                upper = false;
            }
        }
        return out.toString();
    }
}
