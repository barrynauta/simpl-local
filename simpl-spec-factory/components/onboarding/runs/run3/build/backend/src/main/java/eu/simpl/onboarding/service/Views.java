package eu.simpl.onboarding.service;

import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.eidas.EidasCatalogue;
import eu.simpl.onboarding.store.MimeTypeStore.MimeTypeRow;
import eu.simpl.onboarding.store.RequestStore.CommentRow;
import eu.simpl.onboarding.store.RequestStore.DocumentRow;
import eu.simpl.onboarding.store.RequestStore.ExecutionRow;
import eu.simpl.onboarding.store.RequestStore.RequestRow;
import eu.simpl.onboarding.store.RequestStore.SnapshotRule;
import eu.simpl.onboarding.store.TemplateStore.DocTemplateRow;
import eu.simpl.onboarding.store.TemplateStore.TemplateRow;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Maps stored rows to the JSON shapes of the decided OpenAPI (D65). */
public final class Views {

    private Views() {}

    public static Obj participantType(ParticipantType type) {
        return new Obj()
                .with("id", type.id().toString())
                .with("label", type.label())
                .with("value", type.name());
    }

    public static Obj status(RequestStatus status) {
        return new Obj()
                .with("id", status.id().toString())
                .with("label", status.label())
                .with("value", status.name());
    }

    public static Obj mimeType(UUID id, String value, String description) {
        return new Obj()
                .with("id", id.toString())
                .with("value", value)
                .with("description", description == null ? "" : description);
    }

    public static Obj mimeType(MimeTypeRow row) {
        return mimeType(row.id(), row.value(), row.description());
    }

    public static Obj documentTemplate(DocTemplateRow d) {
        return new Obj()
                .with("id", d.id().toString())
                .with("name", d.name())
                .with("description", d.description() == null ? "" : d.description())
                .with("mandatory", d.mandatory())
                .with("mimeType", mimeType(d.mimeTypeId(), d.mimeValue(), d.mimeDescription()))
                .with("type", d.type())
                .with("creationTimestamp", d.createdAt())
                .with("updateTimestamp", d.updatedAt());
    }

    public static List<Obj> identityAttributes(List<String> codes) {
        return codes.stream().map(c -> new Obj().with("code", c)).toList();
    }

    public static Obj template(TemplateRow t, List<DocTemplateRow> docs, List<String> codes) {
        return new Obj()
                .with("id", t.id().toString())
                .with("participantType", participantType(t.participantType()))
                .with("description", t.description() == null ? "" : t.description())
                .with("creationTimestamp", t.createdAt())
                .with("updateTimestamp", t.updatedAt())
                .with(
                        "documentTemplates",
                        docs.stream().map(Views::documentTemplate).toList())
                .with("identityAttributes", identityAttributes(codes))
                .with("expirationTimeframe", t.expirationTimeframe())
                .with("expirationTimeframeTimeUnit", t.expirationUnit())
                .with("applicationInstructions", t.applicationInstructions());
    }

    public static Obj eidasAttribute(EidasCatalogue.Attribute a) {
        return new Obj()
                .with("id", a.id().toString())
                .with("uri", a.uri())
                .with("friendlyName", a.friendlyName())
                .with("humanReadableName", a.humanReadableName())
                .with("category", a.category())
                .with("personType", a.personType());
    }

    public static Obj execution(ExecutionRow e, SnapshotRule rule) {
        List<Obj> remarks = new ArrayList<>();
        if (e.remarks() != null) {
            JsonNode node = eu.simpl.onboarding.integration.Json.tryParse(
                    e.remarks().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            if (node != null && node.isArray()) {
                for (JsonNode r : node) {
                    remarks.add(new Obj()
                            .with("code", r.path("code").asString(null))
                            .with("message", r.path("message").asString(""))
                            .with("ruleName", r.path("ruleName").asString(null)));
                }
            }
        }
        return new Obj()
                .with("id", e.id().toString())
                .with("ruleType", rule.type())
                .with("name", rule.name())
                .with("description", rule.description())
                .with("status", e.status())
                .with("remarks", remarks)
                .with("executionStart", e.executionStart())
                .with("executionEnd", e.executionEnd());
    }

    public static Obj document(DocumentRow d, List<Obj> executions, byte[] content) {
        Obj doc = new Obj().with("id", d.id().toString());
        if (d.documentTemplateId() != null) {
            doc.with(
                    "documentTemplate",
                    new Obj()
                            .with("id", d.documentTemplateId().toString())
                            .with("name", d.templateName())
                            .with("description", d.templateDescription() == null ? "" : d.templateDescription())
                            .with("mandatory", d.mandatory())
                            .with("mimeType", mimeType(d.mimeTypeId(), d.mimeValue(), d.mimeDescription()))
                            .with("type", d.type())
                            .with("creationTimestamp", d.templateCreatedAt())
                            .with("updateTimestamp", d.templateUpdatedAt()));
        }
        doc.with("mimeType", mimeType(d.mimeTypeId(), d.mimeValue(), d.mimeDescription()))
                .with("description", d.description())
                .with("filename", d.filename())
                .with("filesize", d.filesize())
                .with("hasContent", d.hasContent())
                .with("mandatory", d.mandatory());
        if (content != null && content.length > 0) {
            doc.with("content", Base64.getEncoder().encodeToString(content));
        }
        return doc.with("ruleExecutions", executions)
                .with("type", d.type())
                .with(
                        "signatureVerified",
                        d.type() == eu.simpl.onboarding.domain.DocumentType.EIDAS ? d.signatureVerified() : null)
                .with("creationTimestamp", d.createdAt())
                .with("updateTimestamp", d.updatedAt());
    }

    public static Obj comment(CommentRow c) {
        return new Obj()
                .with("id", c.id().toString())
                .with("author", c.author())
                .with("content", c.content())
                .with("creationTimestamp", c.createdAt())
                .with("updateTimestamp", c.updatedAt());
    }

    /** The full request; instructions are read live from the template (SIMPL-19809), omitted when absent. */
    public static Obj request(
            RequestRow r, List<Obj> documents, List<Obj> comments, List<String> codes, String instructions) {
        Obj applicant = new Obj()
                .with("username", r.ownerUsername())
                .with("firstName", r.ownerFirstName())
                .with("lastName", r.ownerLastName())
                .with("email", r.ownerEmail());
        Obj view = new Obj()
                .with("id", r.id().toString())
                .with(
                        "participantId",
                        r.participantId() == null ? null : r.participantId().toString())
                .with("status", status(r.status()))
                .with("applicant", applicant)
                .with("participantType", participantType(r.participantType()));
        if (instructions != null) {
            view.with("onboardingTemplate", Map.of("applicationInstructions", instructions));
        }
        return view.with("organization", r.organization())
                .with("contactEmail", r.contactEmail())
                .with("documents", documents)
                .with("comments", comments)
                .with("identityAttributes", identityAttributes(codes))
                .with("rejectionCause", r.rejectionCause())
                .with("expirationTimeframe", r.expirationTimeframe())
                .with("expirationTimeframeTimeUnit", r.expirationUnit())
                .with("creationTimestamp", r.createdAt())
                .with("updateTimestamp", r.updatedAt())
                .with("lastStatusUpdateTimestamp", r.lastStatusUpdateAt())
                .with("credentialId", r.credentialId());
    }
}
