package eu.simpl.onboarding.store;

import eu.simpl.onboarding.domain.CompositeStrategy;
import eu.simpl.onboarding.domain.EidasCondition;
import eu.simpl.onboarding.domain.EidasPersonType;
import eu.simpl.onboarding.domain.RuleType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Validation rules of templates; composite children are rows with a parent (D8). */
@Repository
public class RuleStore {

    /** One stored rule (top level or child). */
    public record RuleRow(
            UUID id,
            UUID templateId,
            UUID parentId,
            int position,
            RuleType type,
            String name,
            String description,
            Instant validSince,
            Instant validTo,
            boolean active,
            boolean forApproval,
            boolean required,
            UUID documentTemplateId,
            String validationUri,
            CompositeStrategy strategy,
            EidasPersonType personType,
            UUID eidasAttributeId,
            EidasCondition condition,
            String eidasValue,
            Instant createdAt,
            Instant updatedAt) {}

    private final JdbcClient jdbc;

    public RuleStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static <E extends Enum<E>> E en(Class<E> type, String value) {
        return value == null ? null : Enum.valueOf(type, value);
    }

    private static RuleRow map(ResultSet rs, int n) throws SQLException {
        return new RuleRow(
                Db.uuid(rs, "id"),
                Db.uuid(rs, "template_id"),
                Db.uuid(rs, "parent_id"),
                rs.getInt("position"),
                RuleType.valueOf(rs.getString("rule_type")),
                rs.getString("name"),
                rs.getString("description"),
                Db.instant(rs, "valid_since"),
                Db.instant(rs, "valid_to"),
                rs.getBoolean("active"),
                rs.getBoolean("for_approval"),
                rs.getBoolean("required"),
                Db.uuid(rs, "document_template_id"),
                rs.getString("validation_uri"),
                en(CompositeStrategy.class, rs.getString("strategy")),
                en(EidasPersonType.class, rs.getString("eidas_person_type")),
                Db.uuid(rs, "eidas_attribute_id"),
                en(EidasCondition.class, rs.getString("eidas_condition")),
                rs.getString("eidas_value"),
                Db.instant(rs, "created_at"),
                Db.instant(rs, "updated_at"));
    }

    /** Every rule of the template, top level and children, in position order. */
    public List<RuleRow> ofTemplate(UUID templateId) {
        return jdbc.sql("SELECT * FROM validation_rule WHERE template_id = ? ORDER BY position, created_at, id")
                .param(templateId)
                .query(RuleStore::map)
                .list();
    }

    public Optional<RuleRow> topLevel(UUID templateId, UUID id) {
        return jdbc.sql("SELECT * FROM validation_rule WHERE template_id = ? AND id = ? AND parent_id IS NULL")
                .params(templateId, id)
                .query(RuleStore::map)
                .optional();
    }

    public int nextPosition(UUID templateId) {
        return jdbc.sql("SELECT COALESCE(MAX(position) + 1, 0) FROM validation_rule WHERE template_id = ? "
                        + "AND parent_id IS NULL")
                .param(templateId)
                .query(Integer.class)
                .single();
    }

    public void insert(RuleRow r) {
        jdbc.sql("INSERT INTO validation_rule (id, template_id, parent_id, position, rule_type, name, description, "
                        + "valid_since, valid_to, active, for_approval, required, document_template_id, "
                        + "validation_uri, strategy, eidas_person_type, eidas_attribute_id, eidas_condition, "
                        + "eidas_value, created_at, updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")
                .params(
                        r.id(),
                        r.templateId(),
                        r.parentId(),
                        r.position(),
                        r.type().name(),
                        r.name(),
                        r.description(),
                        Db.ts(r.validSince()),
                        Db.ts(r.validTo()),
                        r.active(),
                        r.forApproval(),
                        r.required(),
                        r.documentTemplateId(),
                        r.validationUri(),
                        name(r.strategy()),
                        name(r.personType()),
                        r.eidasAttributeId(),
                        name(r.condition()),
                        r.eidasValue(),
                        Db.ts(r.createdAt()),
                        Db.ts(r.updatedAt()))
                .update();
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    /** Removes a rule; its children go with it (ON DELETE CASCADE). */
    public void delete(UUID id) {
        jdbc.sql("DELETE FROM validation_rule WHERE id = ?").param(id).update();
    }

    public void deleteChildren(UUID parentId) {
        jdbc.sql("DELETE FROM validation_rule WHERE parent_id = ?")
                .param(parentId)
                .update();
    }

    /** True when any request has run this rule or one of its children (an execution exists, D52). */
    public boolean used(UUID ruleId) {
        return jdbc.sql("""
                WITH RECURSIVE tree AS (
                    SELECT id FROM validation_rule WHERE id = :id
                    UNION ALL SELECT v.id FROM validation_rule v JOIN tree t ON v.parent_id = t.id)
                SELECT EXISTS (SELECT 1 FROM request_rule rr JOIN rule_execution e ON e.request_rule_id = rr.root_id
                               WHERE rr.source_rule_id IN (SELECT id FROM tree))""").param("id", ruleId).query(Boolean.class).single();
    }
}
