package eu.simpl.onboarding.store;

import eu.simpl.onboarding.domain.CompositeStrategy;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.EidasCondition;
import eu.simpl.onboarding.domain.EidasPersonType;
import eu.simpl.onboarding.domain.ExecutionStatus;
import eu.simpl.onboarding.domain.ExpirationTimeUnit;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.domain.RuleType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Onboarding requests with their documents, comments, identity attributes, rule snapshot and executions. */
@Repository
public class RequestStore {

    /** One onboarding request. The applicant fields are the snapshot taken at creation (D14). */
    public record RequestRow(
            UUID id,
            String ownerSub,
            String ownerUsername,
            String ownerFirstName,
            String ownerLastName,
            String ownerEmail,
            String organization,
            String contactEmail,
            ParticipantType participantType,
            UUID templateId,
            RequestStatus status,
            String rejectionCause,
            int expirationTimeframe,
            ExpirationTimeUnit expirationUnit,
            String credentialId,
            UUID participantId,
            int submitCount,
            Instant createdAt,
            Instant updatedAt,
            Instant lastStatusUpdateAt,
            long version) {}

    /** One document slot of a request; the content is read separately. */
    public record DocumentRow(
            UUID id,
            UUID requestId,
            int position,
            UUID documentTemplateId,
            String templateName,
            String templateDescription,
            Instant templateCreatedAt,
            Instant templateUpdatedAt,
            String description,
            boolean mandatory,
            UUID mimeTypeId,
            String mimeValue,
            String mimeDescription,
            DocumentType type,
            boolean requestedByNotary,
            String filename,
            long filesize,
            String contentHash,
            Boolean signatureVerified,
            Instant createdAt,
            Instant updatedAt) {

        public boolean hasContent() {
            return filesize > 0;
        }
    }

    /** One comment. */
    public record CommentRow(
            UUID id, UUID requestId, String author, String content, Instant createdAt, Instant updatedAt) {}

    /** One rule of the request's snapshot (D8). */
    public record SnapshotRule(
            UUID id,
            UUID requestId,
            UUID sourceRuleId,
            UUID rootId,
            UUID parentId,
            int position,
            RuleType type,
            String name,
            String description,
            boolean required,
            boolean forApproval,
            UUID documentId,
            String validationUri,
            CompositeStrategy strategy,
            EidasPersonType personType,
            String eidasAttributeUri,
            EidasCondition condition,
            String eidasValue) {}

    /** One execution of a top-level snapshot rule. */
    public record ExecutionRow(
            UUID id,
            UUID requestId,
            UUID requestRuleId,
            ExecutionStatus status,
            String remarks,
            Instant executionStart,
            Instant executionEnd,
            String fingerprint,
            UUID attempt) {}

    /** Filters of GET /onboardingRequests (D34). */
    public record SearchFilter(
            String ownerSub,
            RequestStatus status,
            String organization,
            String email,
            Instant creationFrom,
            Instant creationTo,
            Instant updateFrom,
            Instant updateTo,
            Instant lastStatusFrom,
            Instant lastStatusTo) {}

    private final JdbcClient jdbc;

    public RequestStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static <E extends Enum<E>> E en(Class<E> type, String value) {
        return value == null ? null : Enum.valueOf(type, value);
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    public static String organizationKey(String organization) {
        return organization.trim().toLowerCase(Locale.ROOT);
    }

    private static RequestRow mapRequest(ResultSet rs, int n) throws SQLException {
        return new RequestRow(
                Db.uuid(rs, "id"),
                rs.getString("owner_sub"),
                rs.getString("owner_username"),
                rs.getString("owner_first_name"),
                rs.getString("owner_last_name"),
                rs.getString("owner_email"),
                rs.getString("organization"),
                rs.getString("contact_email"),
                ParticipantType.valueOf(rs.getString("participant_type")),
                Db.uuid(rs, "template_id"),
                RequestStatus.valueOf(rs.getString("status")),
                rs.getString("rejection_cause"),
                rs.getInt("expiration_timeframe"),
                ExpirationTimeUnit.valueOf(rs.getString("expiration_unit")),
                rs.getString("credential_id"),
                Db.uuid(rs, "participant_id"),
                rs.getInt("submit_count"),
                Db.instant(rs, "created_at"),
                Db.instant(rs, "updated_at"),
                Db.instant(rs, "last_status_update_at"),
                rs.getLong("version"));
    }

    private static final String DOC_COLUMNS = "id, request_id, position, document_template_id, template_name, "
            + "template_description, template_created_at, template_updated_at, description, mandatory, mime_type_id, "
            + "mime_value, mime_description, doc_type, requested_by_notary, filename, filesize, content_hash, "
            + "signature_verified, created_at, updated_at";

    private static DocumentRow mapDocument(ResultSet rs, int n) throws SQLException {
        return new DocumentRow(
                Db.uuid(rs, "id"),
                Db.uuid(rs, "request_id"),
                rs.getInt("position"),
                Db.uuid(rs, "document_template_id"),
                rs.getString("template_name"),
                rs.getString("template_description"),
                Db.instant(rs, "template_created_at"),
                Db.instant(rs, "template_updated_at"),
                rs.getString("description"),
                rs.getBoolean("mandatory"),
                Db.uuid(rs, "mime_type_id"),
                rs.getString("mime_value"),
                rs.getString("mime_description"),
                DocumentType.valueOf(rs.getString("doc_type")),
                rs.getBoolean("requested_by_notary"),
                rs.getString("filename"),
                rs.getLong("filesize"),
                rs.getString("content_hash"),
                Db.bool(rs, "signature_verified"),
                Db.instant(rs, "created_at"),
                Db.instant(rs, "updated_at"));
    }

    private static CommentRow mapComment(ResultSet rs, int n) throws SQLException {
        return new CommentRow(
                Db.uuid(rs, "id"),
                Db.uuid(rs, "request_id"),
                rs.getString("author"),
                rs.getString("content"),
                Db.instant(rs, "created_at"),
                Db.instant(rs, "updated_at"));
    }

    private static SnapshotRule mapRule(ResultSet rs, int n) throws SQLException {
        return new SnapshotRule(
                Db.uuid(rs, "id"),
                Db.uuid(rs, "request_id"),
                Db.uuid(rs, "source_rule_id"),
                Db.uuid(rs, "root_id"),
                Db.uuid(rs, "parent_id"),
                rs.getInt("position"),
                RuleType.valueOf(rs.getString("rule_type")),
                rs.getString("name"),
                rs.getString("description"),
                rs.getBoolean("required"),
                rs.getBoolean("for_approval"),
                Db.uuid(rs, "document_id"),
                rs.getString("validation_uri"),
                en(CompositeStrategy.class, rs.getString("strategy")),
                en(EidasPersonType.class, rs.getString("eidas_person_type")),
                rs.getString("eidas_attribute_uri"),
                en(EidasCondition.class, rs.getString("eidas_condition")),
                rs.getString("eidas_value"));
    }

    private static ExecutionRow mapExecution(ResultSet rs, int n) throws SQLException {
        return new ExecutionRow(
                Db.uuid(rs, "id"),
                Db.uuid(rs, "request_id"),
                Db.uuid(rs, "request_rule_id"),
                ExecutionStatus.valueOf(rs.getString("status")),
                rs.getString("remarks"),
                Db.instant(rs, "execution_start"),
                Db.instant(rs, "execution_end"),
                rs.getString("input_fingerprint"),
                Db.uuid(rs, "attempt"));
    }

    // Requests

    public Optional<RequestRow> find(UUID id) {
        return jdbc.sql("SELECT * FROM onboarding_request WHERE id = ?")
                .param(id)
                .query(RequestStore::mapRequest)
                .optional();
    }

    /** Reads and row-locks the request (serialises additive writes without the optimistic lock, D61). */
    public Optional<RequestRow> lock(UUID id) {
        return jdbc.sql("SELECT * FROM onboarding_request WHERE id = ? FOR UPDATE")
                .param(id)
                .query(RequestStore::mapRequest)
                .optional();
    }

    public List<RequestRow> findAll(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT * FROM onboarding_request WHERE id IN (:ids)")
                .param("ids", ids)
                .query(RequestStore::mapRequest)
                .list();
    }

    public void insert(RequestRow r, String organizationKey) {
        jdbc.sql("INSERT INTO onboarding_request (id, owner_sub, owner_username, owner_first_name, owner_last_name, "
                        + "owner_email, organization, organization_key, contact_email, participant_type, template_id, "
                        + "status, rejection_cause, expiration_timeframe, expiration_unit, credential_id, "
                        + "participant_id, submit_count, created_at, updated_at, last_status_update_at, version) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")
                .params(
                        r.id(),
                        r.ownerSub(),
                        r.ownerUsername(),
                        r.ownerFirstName(),
                        r.ownerLastName(),
                        r.ownerEmail(),
                        r.organization(),
                        organizationKey,
                        r.contactEmail(),
                        r.participantType().name(),
                        r.templateId(),
                        r.status().name(),
                        r.rejectionCause(),
                        r.expirationTimeframe(),
                        r.expirationUnit().name(),
                        r.credentialId(),
                        r.participantId(),
                        r.submitCount(),
                        Db.ts(r.createdAt()),
                        Db.ts(r.updatedAt()),
                        Db.ts(r.lastStatusUpdateAt()),
                        r.version())
                .update();
    }

    public long countOfOwner(String ownerSub) {
        return jdbc.sql("SELECT count(*) FROM onboarding_request WHERE owner_sub = ?")
                .param(ownerSub)
                .query(Long.class)
                .single();
    }

    public boolean organizationTaken(String ownerSub, String organizationKey) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM onboarding_request WHERE owner_sub = ? AND organization_key = ?)")
                .params(ownerSub, organizationKey)
                .query(Boolean.class)
                .single();
    }

    /**
     * Status change under the optimistic lock (D61): true when the row still had the expected version and status.
     */
    public boolean changeStatus(
            RequestRow r, RequestStatus to, String rejectionCause, UUID participantId, Instant when) {
        return jdbc.sql("UPDATE onboarding_request SET status = ?, rejection_cause = ?, participant_id = ?, "
                                + "last_status_update_at = ?, updated_at = ?, version = version + 1 "
                                + "WHERE id = ? AND version = ? AND status = ?")
                        .params(
                                to.name(),
                                rejectionCause,
                                participantId,
                                Db.ts(when),
                                Db.ts(when),
                                r.id(),
                                r.version(),
                                r.status().name())
                        .update()
                == 1;
    }

    public void incrementSubmitCount(UUID id) {
        jdbc.sql("UPDATE onboarding_request SET submit_count = submit_count + 1 WHERE id = ?")
                .param(id)
                .update();
    }

    /** Changes of PATCH /onboardingRequests/{id} under the optimistic lock. */
    public boolean updateFields(
            RequestRow r, int timeframe, ExpirationTimeUnit unit, String credentialId, Instant when) {
        return jdbc.sql(
                                "UPDATE onboarding_request SET expiration_timeframe = ?, expiration_unit = ?, "
                                        + "credential_id = ?, updated_at = ?, version = version + 1 WHERE id = ? AND version = ?")
                        .params(timeframe, unit.name(), credentialId, Db.ts(when), r.id(), r.version())
                        .update()
                == 1;
    }

    /** Marks an additive change: updated_at only, the version stays (D61). */
    public void touch(UUID id, Instant when) {
        jdbc.sql("UPDATE onboarding_request SET updated_at = ? WHERE id = ?")
                .params(Db.ts(when), id)
                .update();
    }

    public void delete(UUID id) {
        jdbc.sql("DELETE FROM onboarding_request WHERE id = ?").param(id).update();
    }

    /** One page of the search, newest rules of D34 for the filters. */
    public List<UUID> search(SearchFilter f, String orderBy, int limit, long offset) {
        StringBuilder sql = new StringBuilder("SELECT id FROM onboarding_request");
        List<Object> params = new ArrayList<>();
        where(f, sql, params);
        sql.append(" ORDER BY ").append(orderBy).append(" LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);
        return jdbc.sql(sql.toString()).params(params).query(UUID.class).list();
    }

    public long count(SearchFilter f) {
        StringBuilder sql = new StringBuilder("SELECT count(*) FROM onboarding_request");
        List<Object> params = new ArrayList<>();
        where(f, sql, params);
        return jdbc.sql(sql.toString()).params(params).query(Long.class).single();
    }

    private static void where(SearchFilter f, StringBuilder sql, List<Object> params) {
        List<String> clauses = new ArrayList<>();
        add(clauses, params, f.ownerSub() != null, "owner_sub = ?", f.ownerSub());
        add(clauses, params, f.status() != null, "status = ?", name(f.status()));
        add(clauses, params, f.organization() != null, "organization ILIKE ? ESCAPE '\\'", like(f.organization()));
        add(clauses, params, f.email() != null, "owner_email ILIKE ? ESCAPE '\\'", like(f.email()));
        add(clauses, params, f.creationFrom() != null, "created_at >= ?", Db.ts(f.creationFrom()));
        add(clauses, params, f.creationTo() != null, "created_at <= ?", Db.ts(f.creationTo()));
        add(clauses, params, f.updateFrom() != null, "updated_at >= ?", Db.ts(f.updateFrom()));
        add(clauses, params, f.updateTo() != null, "updated_at <= ?", Db.ts(f.updateTo()));
        add(clauses, params, f.lastStatusFrom() != null, "last_status_update_at >= ?", Db.ts(f.lastStatusFrom()));
        add(clauses, params, f.lastStatusTo() != null, "last_status_update_at <= ?", Db.ts(f.lastStatusTo()));
        if (!clauses.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", clauses));
        }
    }

    private static void add(List<String> clauses, List<Object> params, boolean when, String clause, Object value) {
        if (when) {
            clauses.add(clause);
            params.add(value);
        }
    }

    private static String like(String value) {
        if (value == null) {
            return null;
        }
        return "%" + value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    // Jobs

    public List<UUID> expired(Duration hourLength, int limit) {
        double hourSeconds = hourLength.toNanos() / 1_000_000_000.0;
        return jdbc.sql("SELECT id FROM onboarding_request WHERE status = 'IN_PROGRESS' AND last_status_update_at + "
                        + "(expiration_timeframe * CASE expiration_unit WHEN 'HOUR' THEN 1 WHEN 'DAY' THEN 24 "
                        + "ELSE 8760 END * ?) * interval '1 second' < now() ORDER BY last_status_update_at LIMIT ?")
                .params(hourSeconds, limit)
                .query(UUID.class)
                .list();
    }

    public List<UUID> inStatusSince(RequestStatus status, Instant before, int limit) {
        return jdbc.sql("SELECT id FROM onboarding_request WHERE status = ? AND last_status_update_at < ? "
                        + "ORDER BY last_status_update_at LIMIT ?")
                .params(status.name(), Db.ts(before), limit)
                .query(UUID.class)
                .list();
    }

    public List<UUID> openOfOwner(String ownerSub) {
        return jdbc.sql("SELECT id FROM onboarding_request WHERE owner_sub = ? "
                        + "AND status IN ('IN_PROGRESS', 'EVALUATING', 'IN_REVIEW')")
                .param(ownerSub)
                .query(UUID.class)
                .list();
    }

    // Documents

    public List<DocumentRow> documents(Collection<UUID> requestIds) {
        if (requestIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT " + DOC_COLUMNS + " FROM request_document WHERE request_id IN (:ids) "
                        + "ORDER BY position, created_at")
                .param("ids", requestIds)
                .query(RequestStore::mapDocument)
                .list();
    }

    public Optional<DocumentRow> document(UUID requestId, UUID documentId) {
        return jdbc.sql("SELECT " + DOC_COLUMNS + " FROM request_document WHERE request_id = ? AND id = ?")
                .params(requestId, documentId)
                .query(RequestStore::mapDocument)
                .optional();
    }

    public byte[] content(UUID documentId) {
        return jdbc.sql("SELECT content FROM request_document WHERE id = ?")
                .param(documentId)
                .query((rs, n) -> rs.getBytes(1))
                .optional()
                .orElse(null);
    }

    public int nextDocumentPosition(UUID requestId) {
        return jdbc.sql("SELECT COALESCE(MAX(position) + 1, 0) FROM request_document WHERE request_id = ?")
                .param(requestId)
                .query(Integer.class)
                .single();
    }

    public void insertDocument(DocumentRow d) {
        jdbc.sql("INSERT INTO request_document (" + DOC_COLUMNS
                        + ") VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")
                .params(
                        d.id(),
                        d.requestId(),
                        d.position(),
                        d.documentTemplateId(),
                        d.templateName(),
                        d.templateDescription(),
                        Db.ts(d.templateCreatedAt()),
                        Db.ts(d.templateUpdatedAt()),
                        d.description(),
                        d.mandatory(),
                        d.mimeTypeId(),
                        d.mimeValue(),
                        d.mimeDescription(),
                        d.type().name(),
                        d.requestedByNotary(),
                        d.filename(),
                        d.filesize(),
                        d.contentHash(),
                        d.signatureVerified(),
                        Db.ts(d.createdAt()),
                        Db.ts(d.updatedAt()))
                .update();
    }

    public void setContent(
            UUID documentId, String filename, byte[] content, String hash, Boolean verified, Instant when) {
        jdbc.sql("UPDATE request_document SET filename = ?, filesize = ?, content = ?, content_hash = ?, "
                        + "signature_verified = ?, updated_at = ? WHERE id = ?")
                .params(
                        filename,
                        content == null ? 0 : content.length,
                        content,
                        hash,
                        verified,
                        Db.ts(when),
                        documentId)
                .update();
    }

    // Comments

    public List<CommentRow> comments(Collection<UUID> requestIds) {
        if (requestIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT * FROM request_comment WHERE request_id IN (:ids) ORDER BY created_at DESC, id")
                .param("ids", requestIds)
                .query(RequestStore::mapComment)
                .list();
    }

    public void insertComment(CommentRow c) {
        jdbc.sql("INSERT INTO request_comment (id, request_id, author, content, created_at, updated_at) "
                        + "VALUES (?,?,?,?,?,?)")
                .params(c.id(), c.requestId(), c.author(), c.content(), Db.ts(c.createdAt()), Db.ts(c.updatedAt()))
                .update();
    }

    // Identity attributes

    public List<String> identityAttributes(UUID requestId) {
        return jdbc.sql("SELECT code FROM request_identity_attribute WHERE request_id = ? ORDER BY position")
                .param(requestId)
                .query(String.class)
                .list();
    }

    public List<Object[]> identityAttributes(Collection<UUID> requestIds) {
        if (requestIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT request_id, code FROM request_identity_attribute WHERE request_id IN (:ids) "
                        + "ORDER BY position")
                .param("ids", requestIds)
                .query((rs, n) -> new Object[] {Db.uuid(rs, "request_id"), rs.getString("code")})
                .list();
    }

    public void replaceIdentityAttributes(UUID requestId, List<String> codes) {
        jdbc.sql("DELETE FROM request_identity_attribute WHERE request_id = ?")
                .param(requestId)
                .update();
        int i = 0;
        for (String code : codes) {
            jdbc.sql("INSERT INTO request_identity_attribute (request_id, position, code) VALUES (?,?,?)")
                    .params(requestId, i++, code)
                    .update();
        }
    }

    // Rule snapshot and executions

    public void insertRule(SnapshotRule r) {
        jdbc.sql("INSERT INTO request_rule (id, request_id, source_rule_id, root_id, parent_id, position, rule_type, "
                        + "name, description, required, for_approval, document_id, validation_uri, strategy, "
                        + "eidas_person_type, eidas_attribute_uri, eidas_condition, eidas_value) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")
                .params(
                        r.id(),
                        r.requestId(),
                        r.sourceRuleId(),
                        r.rootId(),
                        r.parentId(),
                        r.position(),
                        r.type().name(),
                        r.name(),
                        r.description(),
                        r.required(),
                        r.forApproval(),
                        r.documentId(),
                        r.validationUri(),
                        name(r.strategy()),
                        name(r.personType()),
                        r.eidasAttributeUri(),
                        name(r.condition()),
                        r.eidasValue())
                .update();
    }

    public List<SnapshotRule> rules(Collection<UUID> requestIds) {
        if (requestIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT * FROM request_rule WHERE request_id IN (:ids) ORDER BY position")
                .param("ids", requestIds)
                .query(RequestStore::mapRule)
                .list();
    }

    public List<ExecutionRow> executions(Collection<UUID> requestIds) {
        if (requestIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT * FROM rule_execution WHERE request_id IN (:ids)")
                .param("ids", requestIds)
                .query(RequestStore::mapExecution)
                .list();
    }

    public void upsertExecution(ExecutionRow e) {
        jdbc.sql("INSERT INTO rule_execution (id, request_id, request_rule_id, status, remarks, execution_start, "
                        + "execution_end, input_fingerprint, attempt) VALUES (?,?,?,?,?,?,?,?,?) "
                        + "ON CONFLICT (request_rule_id) DO UPDATE SET status = EXCLUDED.status, "
                        + "remarks = EXCLUDED.remarks, execution_start = EXCLUDED.execution_start, "
                        + "execution_end = EXCLUDED.execution_end, input_fingerprint = EXCLUDED.input_fingerprint, "
                        + "attempt = EXCLUDED.attempt")
                .params(
                        e.id(),
                        e.requestId(),
                        e.requestRuleId(),
                        e.status().name(),
                        e.remarks(),
                        Db.ts(e.executionStart()),
                        Db.ts(e.executionEnd()),
                        e.fingerprint(),
                        e.attempt())
                .update();
    }

    /** Stores a finished execution only when the attempt is still the current one. */
    public boolean finishExecution(
            UUID executionId, UUID attempt, ExecutionStatus status, String remarks, String fingerprint, Instant when) {
        return jdbc.sql("UPDATE rule_execution SET status = ?, remarks = ?, input_fingerprint = ?, execution_end = ? "
                                + "WHERE id = ? AND attempt = ? AND status = 'IN_PROGRESS'")
                        .params(status.name(), remarks, fingerprint, Db.ts(when), executionId, attempt)
                        .update()
                == 1;
    }

    /** Resets the executions of the rules on a document to NOT_EXECUTED (D10). */
    public void resetExecutionsOfDocument(UUID requestId, UUID documentId) {
        jdbc.sql("UPDATE rule_execution SET status = 'NOT_EXECUTED', remarks = NULL, execution_start = NULL, "
                        + "execution_end = NULL, input_fingerprint = NULL, attempt = NULL WHERE request_id = ? "
                        + "AND request_rule_id IN (SELECT root_id FROM request_rule WHERE request_id = ? "
                        + "AND document_id = ?)")
                .params(requestId, requestId, documentId)
                .update();
    }

    /** Sets every unfinished execution of the request to FAULT (stuck job, D7). */
    public void faultUnfinished(UUID requestId, String remarks, Instant when) {
        jdbc.sql("UPDATE rule_execution SET status = 'FAULT', remarks = ?, execution_end = ?, attempt = NULL "
                        + "WHERE request_id = ? AND status IN ('IN_PROGRESS', 'NOT_EXECUTED')")
                .params(remarks, Db.ts(when), requestId)
                .update();
    }
}
