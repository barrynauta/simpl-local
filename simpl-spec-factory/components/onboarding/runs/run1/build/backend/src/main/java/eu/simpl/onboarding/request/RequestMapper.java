package eu.simpl.onboarding.request;

import eu.simpl.onboarding.api.Dtos.ApplicantDto;
import eu.simpl.onboarding.api.Dtos.CommentDto;
import eu.simpl.onboarding.api.Dtos.DocumentDto;
import eu.simpl.onboarding.api.Dtos.DocumentTemplateDto;
import eu.simpl.onboarding.api.Dtos.ExecutionDto;
import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.MimeTypeDto;
import eu.simpl.onboarding.api.Dtos.ParticipantTypeDto;
import eu.simpl.onboarding.api.Dtos.RemarkDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.api.Dtos.StatusDto;
import eu.simpl.onboarding.api.Dtos.TemplateDataDto;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.simpl.onboarding.persistence.TemplateEntity;
import eu.simpl.onboarding.persistence.TemplateRepository;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Maps the request aggregate to its published representation (OnboardingRequestResponse, Document, Comment). */
@Component
public class RequestMapper {

    private static final TypeReference<List<RemarkDto>> REMARKS = new TypeReference<>() {};

    private final TemplateRepository templates;
    private final JsonMapper mapper;

    public RequestMapper(TemplateRepository templates, JsonMapper mapper) {
        this.templates = templates;
        this.mapper = mapper;
    }

    public static StatusDto status(OnboardingStatus status) {
        return new StatusDto(status.id(), status.label(), status.name());
    }

    public static ParticipantTypeDto participantType(ParticipantType type) {
        return new ParticipantTypeDto(type.id(), type.label(), type.name());
    }

    public RequestDto toDto(RequestEntity r) {
        Map<UUID, String> instructions = r.getTemplateId() == null
                ? Map.of()
                : templates
                        .findById(r.getTemplateId())
                        .filter(t -> t.getApplicationInstructions() != null)
                        .map(t -> Map.of(t.getId(), t.getApplicationInstructions()))
                        .orElse(Map.of());
        return toDto(r, instructions);
    }

    /** Maps a page of requests with one template lookup. */
    public List<RequestDto> toDtos(List<RequestEntity> requests) {
        List<UUID> ids =
                requests.stream().map(RequestEntity::getTemplateId).distinct().toList();
        Map<UUID, String> instructions =
                templates
                        .findAllById(
                                ids.stream().filter(java.util.Objects::nonNull).toList())
                        .stream()
                        .filter(t -> t.getApplicationInstructions() != null)
                        .collect(Collectors.toMap(TemplateEntity::getId, TemplateEntity::getApplicationInstructions));
        return requests.stream().map(r -> toDto(r, instructions)).toList();
    }

    private RequestDto toDto(RequestEntity r, Map<UUID, String> instructions) {
        Map<UUID, List<RuleExecutionEntity>> executionsByDocument = r.getExecutions().stream()
                .filter(e -> e.getDocumentId() != null)
                .collect(Collectors.groupingBy(RuleExecutionEntity::getDocumentId));
        List<DocumentDto> documents = r.getDocuments().stream()
                .map(d -> document(d, executionsByDocument.getOrDefault(d.getId(), List.of()), null))
                .toList();
        List<CommentDto> comments = r.getComments().stream()
                .map(c -> new CommentDto(c.getId(), c.getAuthor(), c.getContent(), c.getCreatedAt(), c.getUpdatedAt()))
                .toList();
        String applicationInstructions = r.getTemplateId() == null ? null : instructions.get(r.getTemplateId());
        return new RequestDto(
                r.getId(),
                r.getParticipantId(),
                status(r.getStatus()),
                new ApplicantDto(
                        r.getApplicantUsername(),
                        r.getApplicantFirstName(),
                        r.getApplicantLastName(),
                        r.getApplicantEmail()),
                participantType(r.getParticipantType()),
                new TemplateDataDto(applicationInstructions),
                r.getOrganization(),
                r.getContactEmail(),
                documents,
                comments,
                r.getIdentityAttributes().stream()
                        .map(IdentityAttributeDto::new)
                        .toList(),
                r.getRejectionCause(),
                r.getExpirationTimeframe(),
                r.getExpirationUnit().name(),
                r.getCreatedAt(),
                r.getUpdatedAt(),
                r.getLastStatusUpdateAt(),
                r.getCredentialId());
    }

    /**
     * Maps a document.
     *
     * @param d the document
     * @param executions its rule executions
     * @param content the content to include (base64), or null to leave it out
     * @return the representation
     */
    public DocumentDto document(DocumentEntity d, List<RuleExecutionEntity> executions, byte[] content) {
        MimeTypeDto mime = d.getMimeTypeId() == null
                ? null
                : new MimeTypeDto(d.getMimeTypeId(), d.getMimeTypeValue(), d.getMimeTypeDescription());
        DocumentTemplateDto template = d.getDocumentTemplateId() == null
                ? null
                : new DocumentTemplateDto(
                        d.getDocumentTemplateId(),
                        d.getName(),
                        d.getDescription(),
                        d.isMandatory(),
                        mime,
                        d.getType().name(),
                        d.getCreatedAt(),
                        d.getCreatedAt());
        List<ExecutionDto> ruleExecutions = new ArrayList<>();
        for (RuleExecutionEntity e : executions) {
            ruleExecutions.add(execution(e));
        }
        return new DocumentDto(
                d.getId(),
                template,
                mime,
                d.getDescription(),
                d.getFilename(),
                d.getFilesize(),
                d.hasContent(),
                d.isMandatory(),
                content == null ? null : Base64.getEncoder().encodeToString(content),
                ruleExecutions,
                d.getType().name(),
                d.getCreatedAt(),
                d.getUpdatedAt());
    }

    private ExecutionDto execution(RuleExecutionEntity e) {
        return new ExecutionDto(
                e.getId(),
                e.getRuleType().name(),
                e.getName(),
                e.getDescription(),
                e.getStatus().name(),
                remarks(e.getRemarks()),
                e.getExecutionStart(),
                e.getExecutionEnd());
    }

    private List<RemarkDto> remarks(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return mapper.readValue(json, REMARKS);
    }

    public String remarksJson(List<RemarkDto> remarks) {
        return mapper.writeValueAsString(remarks);
    }

    public static <T> Map<UUID, T> byId(List<T> items, Function<T, UUID> id) {
        return items.stream().collect(Collectors.toMap(id, Function.identity()));
    }
}
