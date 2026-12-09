package eu.simpl.onboarding.store;

import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.ExpirationTimeUnit;
import eu.simpl.onboarding.domain.ParticipantType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Onboarding procedure templates with their document templates and identity attribute selection (D21). */
@Repository
public class TemplateStore {

    /** One template. */
    public record TemplateRow(
            UUID id,
            ParticipantType participantType,
            String description,
            int expirationTimeframe,
            ExpirationTimeUnit expirationUnit,
            String applicationInstructions,
            Instant createdAt,
            Instant updatedAt) {}

    /** One document template, with its MIME type. */
    public record DocTemplateRow(
            UUID id,
            UUID templateId,
            int position,
            String name,
            String description,
            boolean mandatory,
            UUID mimeTypeId,
            String mimeValue,
            String mimeDescription,
            DocumentType type,
            Instant createdAt,
            Instant updatedAt) {}

    private final JdbcClient jdbc;

    public TemplateStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static TemplateRow mapTemplate(ResultSet rs, int n) throws SQLException {
        return new TemplateRow(
                Db.uuid(rs, "id"),
                ParticipantType.valueOf(rs.getString("participant_type")),
                rs.getString("description"),
                rs.getInt("expiration_timeframe"),
                ExpirationTimeUnit.valueOf(rs.getString("expiration_unit")),
                rs.getString("application_instructions"),
                Db.instant(rs, "created_at"),
                Db.instant(rs, "updated_at"));
    }

    private static DocTemplateRow mapDoc(ResultSet rs, int n) throws SQLException {
        return new DocTemplateRow(
                Db.uuid(rs, "id"),
                Db.uuid(rs, "template_id"),
                rs.getInt("position"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getBoolean("mandatory"),
                Db.uuid(rs, "mime_type_id"),
                rs.getString("mime_value"),
                rs.getString("mime_description"),
                DocumentType.valueOf(rs.getString("doc_type")),
                Db.instant(rs, "created_at"),
                Db.instant(rs, "updated_at"));
    }

    public List<TemplateRow> all() {
        return jdbc.sql("SELECT * FROM onboarding_template ORDER BY participant_type")
                .query(TemplateStore::mapTemplate)
                .list();
    }

    public Optional<TemplateRow> find(UUID id) {
        return jdbc.sql("SELECT * FROM onboarding_template WHERE id = ?")
                .param(id)
                .query(TemplateStore::mapTemplate)
                .optional();
    }

    public Optional<TemplateRow> findForUpdate(UUID id) {
        return jdbc.sql("SELECT * FROM onboarding_template WHERE id = ? FOR UPDATE")
                .param(id)
                .query(TemplateStore::mapTemplate)
                .optional();
    }

    public Optional<TemplateRow> findByType(ParticipantType type) {
        return jdbc.sql("SELECT * FROM onboarding_template WHERE participant_type = ?")
                .param(type.name())
                .query(TemplateStore::mapTemplate)
                .optional();
    }

    public void insert(TemplateRow t) {
        jdbc.sql("INSERT INTO onboarding_template (id, participant_type, description, expiration_timeframe, "
                        + "expiration_unit, application_instructions, created_at, updated_at) VALUES (?,?,?,?,?,?,?,?)")
                .params(
                        t.id(),
                        t.participantType().name(),
                        t.description(),
                        t.expirationTimeframe(),
                        t.expirationUnit().name(),
                        t.applicationInstructions(),
                        Db.ts(t.createdAt()),
                        Db.ts(t.updatedAt()))
                .update();
    }

    public void update(TemplateRow t) {
        jdbc.sql("UPDATE onboarding_template SET participant_type = ?, description = ?, expiration_timeframe = ?, "
                        + "expiration_unit = ?, application_instructions = ?, updated_at = ? WHERE id = ?")
                .params(
                        t.participantType().name(),
                        t.description(),
                        t.expirationTimeframe(),
                        t.expirationUnit().name(),
                        t.applicationInstructions(),
                        Db.ts(t.updatedAt()),
                        t.id())
                .update();
    }

    public void touch(UUID id, Instant when) {
        jdbc.sql("UPDATE onboarding_template SET updated_at = ? WHERE id = ?")
                .params(Db.ts(when), id)
                .update();
    }

    public boolean referencedByRequest(UUID id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM onboarding_request WHERE template_id = ?)")
                .param(id)
                .query(Boolean.class)
                .single();
    }

    public void delete(UUID id) {
        jdbc.sql("DELETE FROM onboarding_template WHERE id = ?").param(id).update();
    }

    private static final String DOC_SELECT = "SELECT d.*, m.value AS mime_value, m.description AS mime_description "
            + "FROM document_template d JOIN mime_type m ON m.id = d.mime_type_id ";

    public List<DocTemplateRow> documents(UUID templateId) {
        return jdbc.sql(DOC_SELECT + "WHERE d.template_id = ? ORDER BY d.position")
                .param(templateId)
                .query(TemplateStore::mapDoc)
                .list();
    }

    public Optional<DocTemplateRow> document(UUID id) {
        return jdbc.sql(DOC_SELECT + "WHERE d.id = ?")
                .param(id)
                .query(TemplateStore::mapDoc)
                .optional();
    }

    public void insertDocument(DocTemplateRow d) {
        jdbc.sql("INSERT INTO document_template (id, template_id, position, name, description, mandatory, "
                        + "mime_type_id, doc_type, created_at, updated_at) VALUES (?,?,?,?,?,?,?,?,?,?)")
                .params(
                        d.id(),
                        d.templateId(),
                        d.position(),
                        d.name(),
                        d.description(),
                        d.mandatory(),
                        d.mimeTypeId(),
                        d.type().name(),
                        Db.ts(d.createdAt()),
                        Db.ts(d.updatedAt()))
                .update();
    }

    public void updateDocument(DocTemplateRow d) {
        jdbc.sql("UPDATE document_template SET position = ?, name = ?, description = ?, mandatory = ?, "
                        + "mime_type_id = ?, updated_at = ? WHERE id = ?")
                .params(
                        d.position(),
                        d.name(),
                        d.description(),
                        d.mandatory(),
                        d.mimeTypeId(),
                        Db.ts(d.updatedAt()),
                        d.id())
                .update();
    }

    public void deleteDocument(UUID id) {
        jdbc.sql("DELETE FROM document_template WHERE id = ?").param(id).update();
    }

    public boolean documentUsedByRule(UUID documentTemplateId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM validation_rule WHERE document_template_id = ?)")
                .param(documentTemplateId)
                .query(Boolean.class)
                .single();
    }

    public List<String> identityAttributes(UUID templateId) {
        return jdbc.sql("SELECT code FROM template_identity_attribute WHERE template_id = ? ORDER BY position")
                .param(templateId)
                .query(String.class)
                .list();
    }

    public void replaceIdentityAttributes(UUID templateId, List<String> codes) {
        jdbc.sql("DELETE FROM template_identity_attribute WHERE template_id = ?")
                .param(templateId)
                .update();
        int i = 0;
        for (String code : codes) {
            jdbc.sql("INSERT INTO template_identity_attribute (template_id, position, code) VALUES (?,?,?)")
                    .params(templateId, i++, code)
                    .update();
        }
    }
}
