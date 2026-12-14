package eu.europa.ec.simpl.onboarding.web;

import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.eidas.EidasAttribute;
import eu.europa.ec.simpl.onboarding.eidas.EidasCatalogue;
import eu.europa.ec.simpl.onboarding.persistence.CommentEntity;
import eu.europa.ec.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.europa.ec.simpl.onboarding.persistence.LabelledValueEntity;
import eu.europa.ec.simpl.onboarding.persistence.MimeTypeEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestRepository;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingStatusEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingStatusRepository;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingTemplateEntity;
import eu.europa.ec.simpl.onboarding.persistence.ParticipantTypeEntity;
import eu.europa.ec.simpl.onboarding.persistence.ParticipantTypeRepository;
import eu.europa.ec.simpl.onboarding.persistence.RequestDocumentEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleSnapshotEntity;
import eu.europa.ec.simpl.onboarding.persistence.ValidationRuleEntity;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Entity to wire mapping (published OpenAPI shapes). */
@Component
public class ApiMapper {

    private final OnboardingStatusRepository statuses;
    private final ParticipantTypeRepository participantTypes;
    private final OnboardingRequestRepository requests;
    private final EidasCatalogue catalogue;
    private final ObjectMapper mapper;

    public ApiMapper(
            OnboardingStatusRepository statuses,
            ParticipantTypeRepository participantTypes,
            OnboardingRequestRepository requests,
            EidasCatalogue catalogue,
            ObjectMapper mapper) {
        this.statuses = statuses;
        this.participantTypes = participantTypes;
        this.requests = requests;
        this.catalogue = catalogue;
        this.mapper = mapper;
    }

    public Dtos.LabelledValue labelled(LabelledValueEntity e) {
        return e == null ? null : new Dtos.LabelledValue(e.getId(), e.getLabel(), e.getValue());
    }

    public Dtos.MimeType mime(MimeTypeEntity e) {
        return e == null ? null : new Dtos.MimeType(e.getId(), e.getValue(), e.getDescription());
    }

    public Dtos.LabelledValue participantType(String value) {
        return participantTypes
                .findByValue(value)
                .map(this::labelled)
                .orElse(new Dtos.LabelledValue(null, value, value));
    }

    // ----- templates -----

    public Dtos.DocumentTemplate documentTemplate(DocumentTemplateEntity d) {
        if (d == null) {
            return null;
        }
        return new Dtos.DocumentTemplate(
                d.getId(),
                d.getName(),
                d.getDescription(),
                d.isMandatory(),
                mime(d.getMimeType()),
                d.getType().name(),
                d.getCreationTimestamp(),
                d.getUpdateTimestamp());
    }

    public Dtos.Template template(OnboardingTemplateEntity t) {
        return new Dtos.Template(
                t.getId(),
                participantType(t.getParticipantType()),
                t.getDescription(),
                t.getCreationTimestamp(),
                t.getUpdateTimestamp(),
                t.getDocumentTemplates().stream().map(this::documentTemplate).toList(),
                identityAttributes(t.getIdentityAttributes()),
                t.getExpirationTimeframe(),
                t.getExpirationTimeframeTimeUnit().name(),
                t.getApplicationInstructions());
    }

    public List<Dtos.IdentityAttribute> identityAttributes(List<String> codes) {
        return codes.stream().map(Dtos.IdentityAttribute::new).toList();
    }

    // ----- rules -----

    public Dtos.EidasAttribute eidasAttribute(EidasAttribute a) {
        return a == null
                ? null
                : new Dtos.EidasAttribute(
                        a.id(),
                        a.uri(),
                        a.friendlyName(),
                        a.humanReadableName(),
                        a.category(),
                        a.personType().name());
    }

    public Dtos.Rule rule(ValidationRuleEntity r) {
        return rule(r, true);
    }

    private Dtos.Rule rule(ValidationRuleEntity r, boolean topLevel) {
        List<Dtos.Rule> children = r.getChildren().isEmpty()
                ? (r.getRuleType() == eu.europa.ec.simpl.onboarding.domain.RuleType.COMPOSITE ? List.of() : null)
                : r.getChildren().stream().map(c -> rule(c, false)).toList();
        return new Dtos.Rule(
                r.getId(),
                r.getRuleType().name(),
                r.getName(),
                r.getDescription(),
                r.getValidSince(),
                r.getValidTo(),
                r.isActive(),
                documentTemplate(r.getDocumentTemplate()),
                r.isForApproval(),
                r.isRequired(),
                topLevel ? requests.isRuleUsed(r.getId()) : null,
                r.getValidationUri(),
                children,
                r.getStrategy() == null ? null : r.getStrategy().name(),
                r.getEidasPersonType() == null ? null : r.getEidasPersonType().name(),
                r.getEidasAttributeId() == null
                        ? null
                        : eidasAttribute(catalogue.byId(r.getEidasAttributeId()).orElse(null)),
                r.getEidasAttributeCondition() == null
                        ? null
                        : r.getEidasAttributeCondition().name(),
                r.getEidasAttributeValue(),
                r.getCreationTimestamp(),
                r.getUpdateTimestamp());
    }

    // ----- requests -----

    public Dtos.LabelledValue status(RequestStatus status) {
        return statuses.findByValue(status.name())
                .map(this::labelled)
                .orElse(new Dtos.LabelledValue(null, status.name(), status.name()));
    }

    public Dtos.Request request(OnboardingRequestEntity r) {
        Map<String, OnboardingStatusEntity> byValue = statuses.findAllByOrderByPositionAsc().stream()
                .collect(Collectors.toMap(OnboardingStatusEntity::getValue, Function.identity()));
        OnboardingStatusEntity st = byValue.get(r.getStatus().name());
        Dtos.LabelledValue status = st == null
                ? new Dtos.LabelledValue(
                        null, r.getStatus().name(), r.getStatus().name())
                : labelled(st);
        ParticipantTypeEntity pt =
                participantTypes.findByValue(r.getParticipantType()).orElse(null);
        String instructions = r.getApplicationInstructions();
        return new Dtos.Request(
                r.getId(),
                r.getParticipantId(),
                status,
                new Dtos.Applicant(
                        r.getApplicantUsername(),
                        r.getApplicantFirstName(),
                        r.getApplicantLastName(),
                        r.getApplicantEmail()),
                pt == null
                        ? new Dtos.LabelledValue(null, r.getParticipantType(), r.getParticipantType())
                        : labelled(pt),
                new Dtos.TemplateData(instructions),
                r.getOrganization(),
                r.getContactEmail(),
                r.getDocuments().stream().map(d -> document(r, d, false)).toList(),
                r.getComments().stream()
                        .sorted(Comparator.comparing(CommentEntity::getCreationTimestamp)
                                .reversed())
                        .map(this::comment)
                        .toList(),
                identityAttributes(r.getIdentityAttributes()),
                r.getRejectionCause(),
                r.getExpirationTimeframe(),
                r.getExpirationTimeframeTimeUnit().name(),
                r.getCreationTimestamp(),
                r.getUpdateTimestamp(),
                r.getLastStatusUpdateTimestamp(),
                r.getCredentialId());
    }

    public Dtos.Comment comment(CommentEntity c) {
        return new Dtos.Comment(
                c.getId(), c.getAuthor(), c.getContent(), c.getCreationTimestamp(), c.getUpdateTimestamp());
    }

    public Dtos.Document document(OnboardingRequestEntity r, RequestDocumentEntity d, boolean withContent) {
        Dtos.MimeType mime = d.getMimeTypeValue() == null
                ? null
                : new Dtos.MimeType(d.getMimeTypeId(), d.getMimeTypeValue(), d.getMimeTypeDescription());
        Dtos.DocumentTemplate template = d.getDocumentTemplateId() == null
                ? null
                : new Dtos.DocumentTemplate(
                        d.getDocumentTemplateId(),
                        d.getTemplateName(),
                        d.getTemplateDescription(),
                        d.getTemplateMandatory(),
                        mime,
                        d.getTemplateType() == null ? null : d.getTemplateType().name(),
                        null,
                        null);
        List<Dtos.RuleExecution> executions = new ArrayList<>();
        for (RuleSnapshotEntity s : r.getRuleSnapshots()) {
            if (s.references(d.getId()) && s.getExecution() != null) {
                executions.add(execution(s, s.getExecution()));
            }
        }
        return new Dtos.Document(
                d.getId(),
                template,
                mime,
                d.getDescription(),
                d.getFilename(),
                d.getFilesize() == null ? 0L : d.getFilesize(),
                d.hasContent(),
                d.isMandatory(),
                withContent && d.getContent() != null ? Base64.getEncoder().encodeToString(d.getContent()) : null,
                executions,
                d.getType().name(),
                d.getCreationTimestamp(),
                d.getUpdateTimestamp());
    }

    public Dtos.RuleExecution execution(RuleSnapshotEntity s, RuleExecutionEntity e) {
        return new Dtos.RuleExecution(
                e.getId(),
                s.getRuleType().name(),
                s.getName(),
                s.getDescription(),
                e.getStatus().name(),
                remarks(e.getRemarks()),
                e.getExecutionStart(),
                e.getExecutionEnd());
    }

    private List<Dtos.Remark> remarks(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return mapper.readValue(json, new TypeReference<List<Dtos.Remark>>() {});
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}
