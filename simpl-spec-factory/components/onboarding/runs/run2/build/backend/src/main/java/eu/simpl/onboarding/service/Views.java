package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.ApplicantDto;
import eu.simpl.onboarding.api.Dtos.CommentDto;
import eu.simpl.onboarding.api.Dtos.DocumentDto;
import eu.simpl.onboarding.api.Dtos.DocumentTemplateDto;
import eu.simpl.onboarding.api.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.api.Dtos.ExecutionDto;
import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.MimeTypeDto;
import eu.simpl.onboarding.api.Dtos.ParticipantTypeDto;
import eu.simpl.onboarding.api.Dtos.RemarkDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.api.Dtos.StatusDto;
import eu.simpl.onboarding.api.Dtos.TemplateDataDto;
import eu.simpl.onboarding.api.Dtos.TemplateDto;
import eu.simpl.onboarding.domain.Enums.ParticipantTypeValue;
import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.domain.ReferenceData;
import eu.simpl.onboarding.domain.RuleSnapshot;
import eu.simpl.onboarding.persistence.CommentEntity;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.simpl.onboarding.persistence.TemplateEntity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Builds the response bodies from the stored entities; loads children of a page of requests in batches. */
@Component
public class Views {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final Repositories.MimeTypes mimeTypes;
    private final Repositories.Documents documents;
    private final Repositories.Comments comments;
    private final Repositories.Executions executions;
    private final Repositories.Templates templates;
    private final Repositories.DocumentTemplates documentTemplates;

    public Views(Repositories.MimeTypes mimeTypes, Repositories.Documents documents, Repositories.Comments comments,
                 Repositories.Executions executions, Repositories.Templates templates,
                 Repositories.DocumentTemplates documentTemplates) {
        this.mimeTypes = mimeTypes;
        this.documents = documents;
        this.comments = comments;
        this.executions = executions;
        this.templates = templates;
        this.documentTemplates = documentTemplates;
    }

    public static StatusDto status(String value) {
        RequestStatus s = RequestStatus.valueOf(value);
        return new StatusDto(s.id(), s.label(), s.name());
    }

    public static ParticipantTypeDto participantType(String value) {
        ParticipantTypeValue p = ParticipantTypeValue.valueOf(value);
        return new ParticipantTypeDto(p.id(), p.label(), p.name());
    }

    public static MimeTypeDto mimeType(MimeTypeEntity m) {
        return m == null ? null : new MimeTypeDto(m.getId(), m.getValue(), m.getDescription());
    }

    public Map<UUID, MimeTypeEntity> mimeTypes(Collection<UUID> ids) {
        return mimeTypes.findAllById(new HashSet<>(ids)).stream()
                .collect(Collectors.toMap(MimeTypeEntity::getId, m -> m));
    }

    @Transactional(readOnly = true)
    public RequestDto request(RequestEntity r) {
        return requests(List.of(r)).get(0);
    }

    /** The full request bodies of a page of requests, with three batch queries. */
    @Transactional(readOnly = true)
    public List<RequestDto> requests(List<RequestEntity> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = list.stream().map(RequestEntity::getId).toList();
        Map<UUID, List<DocumentEntity>> docs = documents.findByRequestIdInOrderByPositionAsc(ids).stream()
                .collect(Collectors.groupingBy(DocumentEntity::getRequestId));
        Map<UUID, List<CommentEntity>> notes = comments.findByRequestIdInOrderByCreatedAtDesc(ids).stream()
                .collect(Collectors.groupingBy(CommentEntity::getRequestId));
        Map<UUID, List<RuleExecutionEntity>> execs = executions.findByRequestIdInOrderByPositionAsc(ids).stream()
                .collect(Collectors.groupingBy(RuleExecutionEntity::getRequestId));
        Set<UUID> mimeIds = docs.values().stream().flatMap(List::stream).map(DocumentEntity::getMimeTypeId)
                .collect(Collectors.toSet());
        Map<UUID, MimeTypeEntity> mimes = mimeTypes(mimeIds);
        Set<UUID> templateIds = list.stream().map(RequestEntity::getTemplateId).collect(Collectors.toSet());
        Map<UUID, TemplateEntity> tpls = templates.findAllById(templateIds).stream()
                .collect(Collectors.toMap(TemplateEntity::getId, t -> t));
        List<RequestDto> out = new ArrayList<>();
        for (RequestEntity r : list) {
            List<ExecutionDto> none = List.of();
            Map<UUID, List<ExecutionDto>> byDoc = executionsByDocument(execs.getOrDefault(r.getId(), List.of()));
            List<DocumentDto> documentDtos = docs.getOrDefault(r.getId(), List.of()).stream()
                    .map(d -> document(d, mimes.get(d.getMimeTypeId()), byDoc.getOrDefault(d.getId(), none), null))
                    .toList();
            List<CommentDto> commentDtos = notes.getOrDefault(r.getId(), List.of()).stream()
                    .map(c -> new CommentDto(c.getId(), c.getAuthor(), c.getContent(), c.getCreatedAt(),
                            c.getUpdatedAt()))
                    .toList();
            TemplateEntity t = tpls.get(r.getTemplateId());
            String instructions = t == null ? null : blankToNull(t.getApplicationInstructions());
            out.add(new RequestDto(r.getId(), r.getParticipantId(), status(r.getStatus()),
                    new ApplicantDto(r.getApplicantUsername(), r.getApplicantFirstName(), r.getApplicantLastName(),
                            r.getApplicantEmail()),
                    participantType(r.getParticipantType()), new TemplateDataDto(instructions),
                    r.getOrganization(), r.getContactEmail(), documentDtos, commentDtos,
                    r.getIdentityAttributes().stream().map(IdentityAttributeDto::new).toList(),
                    r.getRejectionCause(), r.getExpirationTimeframe(), r.getExpirationUnit(), r.getCreatedAt(),
                    r.getUpdatedAt(), r.getLastStatusUpdateAt(), r.getCredentialId()));
        }
        return out;
    }

    /** One document, with its content when content is given (GET document). */
    public DocumentDto document(DocumentEntity d, MimeTypeEntity mime, List<ExecutionDto> ruleExecutions,
                                String base64Content) {
        DocumentTemplateDto template = d.getDocumentTemplateId() == null ? null
                : new DocumentTemplateDto(d.getDocumentTemplateId(), d.getDtName(), d.getDtDescription(),
                d.getMandatory(), mimeType(mime), d.getType(), d.getDtCreatedAt(), d.getDtUpdatedAt());
        boolean hasContent = d.getFilesize() != null && d.getFilesize() > 0;
        Boolean verified = "EIDAS".equals(d.getType()) && hasContent ? Boolean.TRUE.equals(d.getEidasVerified())
                : null;
        return new DocumentDto(d.getId(), template, mimeType(mime), d.getDescription(), d.getFilename(),
                d.getFilesize(), hasContent, d.getMandatory(), base64Content, ruleExecutions, d.getType(),
                d.getCreatedAt(), d.getUpdatedAt(), verified);
    }

    public Map<UUID, List<ExecutionDto>> executionsByDocument(List<RuleExecutionEntity> list) {
        Map<UUID, List<ExecutionDto>> out = new HashMap<>();
        for (RuleExecutionEntity e : list) {
            if (e.getAnchorDocumentId() == null) {
                continue;
            }
            out.computeIfAbsent(e.getAnchorDocumentId(), k -> new ArrayList<>()).add(execution(e));
        }
        return out;
    }

    public static ExecutionDto execution(RuleExecutionEntity e) {
        RuleSnapshot rule = RuleSnapshot.fromJson(e.getDefinition());
        return new ExecutionDto(e.getId(), rule.ruleType(), rule.name(), rule.description(), e.getStatus(),
                remarks(e.getRemarks()), e.getExecutionStart(), e.getExecutionEnd());
    }

    public static List<RemarkDto> remarks(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return MAPPER.readValue(json, new TypeReference<List<RemarkDto>>() { });
    }

    public static String remarksJson(List<RemarkDto> remarks) {
        return remarks == null || remarks.isEmpty() ? null : MAPPER.writeValueAsString(remarks);
    }

    @Transactional(readOnly = true)
    public TemplateDto template(TemplateEntity t) {
        List<DocumentTemplateEntity> dts = documentTemplates.findByTemplateIdOrderByPositionAsc(t.getId());
        Map<UUID, MimeTypeEntity> mimes = mimeTypes(dts.stream().map(DocumentTemplateEntity::getMimeTypeId).toList());
        return new TemplateDto(t.getId(), participantType(t.getParticipantType()),
                t.getDescription() == null ? "" : t.getDescription(), t.getCreatedAt(), t.getUpdatedAt(),
                dts.stream().map(dt -> documentTemplate(dt, mimes.get(dt.getMimeTypeId()))).toList(),
                t.getIdentityAttributes().stream().map(IdentityAttributeDto::new).toList(),
                t.getExpirationTimeframe(), t.getExpirationUnit(), blankToNull(t.getApplicationInstructions()));
    }

    public static DocumentTemplateDto documentTemplate(DocumentTemplateEntity dt, MimeTypeEntity mime) {
        return new DocumentTemplateDto(dt.getId(), dt.getName(), dt.getDescription() == null ? "" : dt.getDescription(),
                dt.getMandatory(), mimeType(mime), dt.getType(), dt.getCreatedAt(), dt.getUpdatedAt());
    }

    public static EidasAttributeDto eidasAttribute(ReferenceData.EidasAttribute a, String value) {
        return new EidasAttributeDto(a.id(), a.uri(), a.friendlyName(), a.humanReadableName(), a.category(),
                a.personType().name(), value);
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
