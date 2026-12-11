package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.ApplicantDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.CommentDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.DocumentDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.DocumentTemplateDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.ExecutionDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.IdentityAttributeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.MimeTypeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.ParticipantTypeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RemarkDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RequestDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RuleDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.StatusDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.TemplateDataDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.TemplateDto;
import eu.europa.ec.simpl.onboarding.domain.CommentEntity;
import eu.europa.ec.simpl.onboarding.domain.DocumentTemplateEntity;
import eu.europa.ec.simpl.onboarding.domain.MimeTypeEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestDocumentEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestRuleEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.domain.RuleEntity;
import eu.europa.ec.simpl.onboarding.domain.StatusEntity;
import eu.europa.ec.simpl.onboarding.domain.TemplateEntity;
import eu.europa.ec.simpl.onboarding.repo.MimeTypeRepository;
import eu.europa.ec.simpl.onboarding.repo.RuleRepository;
import eu.europa.ec.simpl.onboarding.repo.StatusRepository;
import eu.europa.ec.simpl.onboarding.repo.TemplateRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Entity to wire shape. Call inside a transaction: it reads collections and reference data. */
@Component
public class Mapper {

    private final MimeTypeRepository mimeTypes;
    private final StatusRepository statuses;
    private final TemplateRepository templates;
    private final RuleRepository rules;
    private final ParticipantTypes participantTypes;
    private final EidasCatalogue eidas;
    private final JsonMapper json;

    public Mapper(
            MimeTypeRepository mimeTypes,
            StatusRepository statuses,
            TemplateRepository templates,
            RuleRepository rules,
            ParticipantTypes participantTypes,
            EidasCatalogue eidas,
            JsonMapper json) {
        this.mimeTypes = mimeTypes;
        this.statuses = statuses;
        this.templates = templates;
        this.rules = rules;
        this.participantTypes = participantTypes;
        this.eidas = eidas;
        this.json = json;
    }

    public MimeTypeDto mime(MimeTypeEntity m) {
        return m == null ? null : new MimeTypeDto(m.id, m.value, m.description);
    }

    public MimeTypeDto mime(UUID id) {
        return id == null ? null : mimeTypes.findById(id).map(this::mime).orElse(null);
    }

    public ParticipantTypeDto participantType(UUID id) {
        return participantTypes
                .byId(id)
                .map(p -> new ParticipantTypeDto(p.id, p.label, p.value))
                .orElse(null);
    }

    public StatusDto status(StatusEntity s) {
        return new StatusDto(s.id, s.label, s.value);
    }

    public StatusDto status(RequestStatus s) {
        return statuses.findByValue(s).map(this::status).orElse(new StatusDto(null, s.defaultLabel(), s));
    }

    public String label(RequestStatus s) {
        return statuses.findByValue(s).map(e -> e.label).orElse(s.defaultLabel());
    }

    // ---------- templates ----------

    public DocumentTemplateDto documentTemplate(DocumentTemplateEntity d) {
        return new DocumentTemplateDto(
                d.id, d.name, d.description, d.mandatory, mime(d.mimeTypeId), d.type, d.createdAt, d.updatedAt);
    }

    public TemplateDto template(TemplateEntity t) {
        return new TemplateDto(
                t.id,
                participantType(t.participantTypeId),
                t.description,
                t.createdAt,
                t.updatedAt,
                t.documents.stream().map(this::documentTemplate).toList(),
                t.identityAttributes.stream().map(IdentityAttributeDto::new).toList(),
                t.expirationTimeframe,
                t.expirationUnit,
                t.applicationInstructions);
    }

    public RuleDto rule(RuleEntity r, TemplateEntity t, boolean top) {
        DocumentTemplateDto doc = null;
        if (r.documentTemplateId != null) {
            doc = t.documents.stream()
                    .filter(d -> d.id.equals(r.documentTemplateId))
                    .findFirst()
                    .map(this::documentTemplate)
                    .orElse(null);
        }
        List<RuleDto> children = r.children.isEmpty()
                ? null
                : r.children.stream().map(c -> rule(c, t, false)).toList();
        return new RuleDto(
                r.id,
                r.ruleType,
                r.name,
                r.description,
                r.validSince,
                r.validTo,
                r.active,
                doc,
                r.forApproval,
                r.required,
                top ? rules.usedByRequests(r.id) : null,
                r.validationUri,
                children,
                r.strategy,
                r.eidasPersonType,
                r.eidasAttributeId == null
                        ? null
                        : eidas.byId(r.eidasAttributeId).orElse(null),
                r.eidasCondition,
                r.eidasValue,
                r.createdAt,
                r.updatedAt);
    }

    // ---------- requests ----------

    public RequestDto request(RequestEntity r) {
        Map<UUID, List<ExecutionDto>> executions = executionsByDocument(r);
        String instructions = templates
                .findById(r.templateId)
                .map(t -> t.applicationInstructions)
                .orElse(null);
        return new RequestDto(
                r.id,
                r.participantId,
                status(r.status),
                new ApplicantDto(r.applicantUsername, r.applicantFirstName, r.applicantLastName, r.applicantEmail),
                participantType(r.participantTypeId),
                new TemplateDataDto(instructions),
                r.organization,
                r.contactEmail,
                r.documents.stream()
                        .map(d -> document(d, executions.getOrDefault(d.id, List.of()), null))
                        .toList(),
                // SIMPL-5152: newest comment first
                r.comments.stream()
                        .sorted(java.util.Comparator.comparing(
                                        (eu.europa.ec.simpl.onboarding.domain.CommentEntity c) -> c.createdAt)
                                .reversed())
                        .map(this::comment)
                        .toList(),
                r.identityAttributes.stream().map(IdentityAttributeDto::new).toList(),
                r.rejectionCause,
                r.expirationTimeframe,
                r.expirationUnit,
                r.createdAt,
                r.updatedAt,
                r.lastStatusUpdateAt,
                r.credentialId);
    }

    public DocumentDto document(RequestEntity r, RequestDocumentEntity d, byte[] content) {
        return document(d, executionsByDocument(r).getOrDefault(d.id, List.of()), content);
    }

    DocumentDto document(RequestDocumentEntity d, List<ExecutionDto> executions, byte[] content) {
        MimeTypeDto mime = d.mimeTypeId == null && d.mimeValue == null
                ? null
                : new MimeTypeDto(d.mimeTypeId, d.mimeValue, d.mimeDescription);
        DocumentTemplateDto template = d.documentTemplateId == null
                ? null
                : new DocumentTemplateDto(
                        d.documentTemplateId,
                        d.templateName,
                        d.templateDescription,
                        d.mandatory,
                        mime,
                        d.type,
                        null,
                        null);
        return new DocumentDto(
                d.id,
                template,
                mime,
                d.description,
                d.filename,
                d.hasContent() ? d.filesize : null,
                d.hasContent(),
                d.mandatory,
                content,
                executions,
                d.type,
                d.createdAt,
                d.updatedAt);
    }

    public CommentDto comment(CommentEntity c) {
        return new CommentDto(c.id, c.author, c.content, c.createdAt, c.updatedAt);
    }

    Map<UUID, List<ExecutionDto>> executionsByDocument(RequestEntity r) {
        Map<UUID, List<ExecutionDto>> out = new HashMap<>();
        for (RequestRuleEntity rule : r.rules) {
            ExecutionDto e = execution(rule);
            for (UUID docId : documentsOf(rule)) {
                out.computeIfAbsent(docId, k -> new ArrayList<>()).add(e);
            }
        }
        return out;
    }

    public static Set<UUID> documentsOf(RequestRuleEntity rule) {
        Set<UUID> ids = new LinkedHashSet<>();
        collect(rule, ids);
        return ids;
    }

    private static void collect(RequestRuleEntity rule, Set<UUID> ids) {
        if (rule.documentId != null) {
            ids.add(rule.documentId);
        }
        for (RequestRuleEntity c : rule.children) {
            collect(c, ids);
        }
    }

    public ExecutionDto execution(RequestRuleEntity rule) {
        return new ExecutionDto(
                rule.id,
                rule.ruleType,
                rule.name,
                rule.description,
                rule.status,
                remarks(rule.remarks),
                rule.executionStart,
                rule.executionEnd);
    }

    public List<RemarkDto> remarks(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        try {
            return json.readValue(text, new TypeReference<List<RemarkDto>>() {});
        } catch (RuntimeException e) {
            return List.of(new RemarkDto(null, text, null));
        }
    }

    public String remarksJson(List<RemarkDto> remarks) {
        return remarks == null || remarks.isEmpty() ? null : json.writeValueAsString(remarks);
    }
}
