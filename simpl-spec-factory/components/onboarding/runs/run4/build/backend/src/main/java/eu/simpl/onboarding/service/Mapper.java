package eu.simpl.onboarding.service;

import eu.simpl.onboarding.domain.DocumentTemplate;
import eu.simpl.onboarding.domain.MimeType;
import eu.simpl.onboarding.domain.MimeTypeRepository;
import eu.simpl.onboarding.domain.OnboardingRequest;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.ParticipantTypeRepository;
import eu.simpl.onboarding.domain.RequestComment;
import eu.simpl.onboarding.domain.RequestCommentRepository;
import eu.simpl.onboarding.domain.RequestDocument;
import eu.simpl.onboarding.domain.RequestDocumentRepository;
import eu.simpl.onboarding.domain.RuleExecution;
import eu.simpl.onboarding.domain.RuleExecutionRepository;
import eu.simpl.onboarding.domain.StatusLabel;
import eu.simpl.onboarding.domain.StatusLabelRepository;
import eu.simpl.onboarding.domain.Template;
import eu.simpl.onboarding.web.Dtos.ApplicantDto;
import eu.simpl.onboarding.web.Dtos.CommentDto;
import eu.simpl.onboarding.web.Dtos.DocumentDto;
import eu.simpl.onboarding.web.Dtos.DocumentTemplateDto;
import eu.simpl.onboarding.web.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.web.Dtos.ExecutionDto;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.web.Dtos.MimeTypeDto;
import eu.simpl.onboarding.web.Dtos.ParticipantTypeDto;
import eu.simpl.onboarding.web.Dtos.RemarkDto;
import eu.simpl.onboarding.web.Dtos.RequestDto;
import eu.simpl.onboarding.web.Dtos.RuleDto;
import eu.simpl.onboarding.web.Dtos.StatusDto;
import eu.simpl.onboarding.web.Dtos.TemplateDataDto;
import eu.simpl.onboarding.web.Dtos.TemplateDto;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Builds the answer shapes of the contract from the stored rows, loading related rows in batches. */
@Component
public class Mapper {

    private final ParticipantTypeRepository participantTypes;
    private final StatusLabelRepository statuses;
    private final MimeTypeRepository mimeTypes;
    private final RequestDocumentRepository documents;
    private final RuleExecutionRepository executions;
    private final RequestCommentRepository comments;
    private final JsonMapper json;

    public Mapper(ParticipantTypeRepository participantTypes, StatusLabelRepository statuses,
                  MimeTypeRepository mimeTypes, RequestDocumentRepository documents,
                  RuleExecutionRepository executions, RequestCommentRepository comments, JsonMapper json) {
        this.participantTypes = participantTypes;
        this.statuses = statuses;
        this.mimeTypes = mimeTypes;
        this.documents = documents;
        this.executions = executions;
        this.comments = comments;
        this.json = json;
    }

    public ParticipantTypeDto participantType(ParticipantType p) {
        return p == null ? null : new ParticipantTypeDto(p.id, p.label, p.value);
    }

    public StatusDto status(StatusLabel s) {
        return new StatusDto(s.id, s.label, s.value.name());
    }

    public MimeTypeDto mimeType(MimeType m) {
        return m == null ? null : new MimeTypeDto(m.id, m.value, m.description);
    }

    public Map<UUID, MimeType> mimeTypesById(Collection<UUID> ids) {
        return mimeTypes.findAllById(Set.copyOf(ids.stream().filter(java.util.Objects::nonNull).toList())).stream()
                .collect(Collectors.toMap(m -> m.id, Function.identity()));
    }

    public DocumentTemplateDto documentTemplate(DocumentTemplate d, Map<UUID, MimeType> mimes) {
        MimeType m = mimes.get(d.mimeTypeId);
        return new DocumentTemplateDto(d.id, d.name, d.description, d.mandatory, mimeType(m), d.docType.name(),
                d.createdAt, d.updatedAt);
    }

    public TemplateDto template(Template t, List<DocumentTemplate> docs) {
        Map<UUID, MimeType> mimes = mimeTypesById(docs.stream().map(d -> d.mimeTypeId).toList());
        ParticipantType p = participantTypes.findById(t.participantTypeId).orElse(null);
        return new TemplateDto(t.id, participantType(p), t.description, t.createdAt, t.updatedAt,
                docs.stream().map(d -> documentTemplate(d, mimes)).toList(),
                t.identityAttributes.stream().map(IdentityAttributeDto::new).toList(),
                t.expirationTimeframe, t.expirationUnit.name(), t.applicationInstructions);
    }

    public List<IdentityAttributeDto> identityAttributes(List<String> codes) {
        return codes.stream().map(IdentityAttributeDto::new).toList();
    }

    public EidasAttributeDto eidasAttribute(EidasCatalogue.Entry e, String value) {
        return new EidasAttributeDto(e.id(), e.uri(), e.friendlyName(), e.humanReadableName(), e.category(),
                e.personType(), value);
    }

    public RuleDto rule(RuleDef r, Map<UUID, DocumentTemplate> docs, Map<UUID, MimeType> mimes, Boolean used) {
        DocumentTemplate d = r.documentTemplateId() == null ? null : docs.get(r.documentTemplateId());
        DocumentTemplateDto dt = d != null ? documentTemplate(d, mimes)
                : r.documentTemplateId() == null ? null
                : new DocumentTemplateDto(r.documentTemplateId(), null, null, null, null, null, null, null);
        EidasAttributeDto attr = r.eidasAttributeId() == null ? null
                : EidasCatalogue.byId(r.eidasAttributeId()).map(e -> eidasAttribute(e, null))
                .orElse(new EidasAttributeDto(r.eidasAttributeId(), null, null, null, null, null, null));
        List<RuleDto> children = r.rules() == null ? null
                : r.rules().stream().map(c -> rule(c, docs, mimes, null)).toList();
        return new RuleDto(r.id(), r.ruleType(), r.name(), r.description(), r.validSince(), r.validTo(), r.active(),
                dt, r.forApproval(), r.required(), used, r.validationUri(), children, r.strategy(),
                r.eidasPersonType(), attr, r.eidasAttributeCondition(), r.eidasAttributeValue(), r.createdAt(),
                r.updatedAt());
    }

    // ---------- requests ----------

    public RequestDto request(OnboardingRequest r) {
        return requests(List.of(r)).getFirst();
    }

    /** Maps a page of requests with five batched queries (no N+1). */
    public List<RequestDto> requests(List<OnboardingRequest> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = list.stream().map(r -> r.id).toList();
        Map<UUID, List<RequestDocument>> docsByRequest = documents.findByRequestIdIn(ids).stream()
                .sorted(Comparator.comparingInt(d -> d.position))
                .collect(Collectors.groupingBy(d -> d.requestId, HashMap::new, Collectors.toList()));
        Map<UUID, List<RuleExecution>> execByDoc = new HashMap<>();
        for (RuleExecution e : executions.findByRequestIdIn(ids)) {
            if (e.documentId != null) {
                execByDoc.computeIfAbsent(e.documentId, k -> new ArrayList<>()).add(e);
            }
        }
        execByDoc.values().forEach(l -> l.sort(Comparator.comparingInt(e -> e.position)));
        Map<UUID, List<RequestComment>> commentsByRequest = comments.findByRequestIdIn(ids).stream()
                .sorted(Comparator.comparing((RequestComment c) -> c.createdAt).reversed())
                .collect(Collectors.groupingBy(c -> c.requestId, HashMap::new, Collectors.toList()));
        Map<UUID, ParticipantType> types = participantTypes.findAll().stream()
                .collect(Collectors.toMap(p -> p.id, Function.identity()));
        Map<String, StatusLabel> labels = statuses.findAll().stream()
                .collect(Collectors.toMap(s -> s.value.name(), Function.identity()));
        Map<UUID, MimeType> mimes = mimeTypesById(docsByRequest.values().stream().flatMap(List::stream)
                .map(d -> d.mimeTypeId).toList());

        List<RequestDto> out = new ArrayList<>(list.size());
        for (OnboardingRequest r : list) {
            List<DocumentDto> docs = docsByRequest.getOrDefault(r.id, List.of()).stream()
                    .map(d -> document(d, mimes, execByDoc.getOrDefault(d.id, List.of()), null)).toList();
            List<CommentDto> cs = commentsByRequest.getOrDefault(r.id, List.of()).stream()
                    .map(c -> new CommentDto(c.id, c.author, c.content, c.createdAt, c.updatedAt)).toList();
            TemplateDataDto templateData = r.applicationInstructions == null ? null
                    : new TemplateDataDto(r.applicationInstructions);
            out.add(new RequestDto(r.id, r.participantId, status(labels.get(r.status.name())),
                    new ApplicantDto(r.applicantUsername, r.applicantFirstName, r.applicantLastName, r.applicantEmail),
                    participantType(types.get(r.participantTypeId)), templateData, r.organization, r.contactEmail,
                    docs, cs, identityAttributes(r.identityAttributes), r.rejectionCause, r.expirationTimeframe,
                    r.expirationUnit.name(), r.createdAt, r.updatedAt, r.lastStatusUpdateAt, r.credentialId));
        }
        return out;
    }

    public DocumentDto document(RequestDocument d, Map<UUID, MimeType> mimes, List<RuleExecution> execs,
                                String content) {
        MimeType m = mimes.get(d.mimeTypeId);
        MimeTypeDto mime = m != null ? mimeType(m) : new MimeTypeDto(d.mimeTypeId, d.mimeValue, null);
        DocumentTemplateDto template = new DocumentTemplateDto(d.documentTemplateId != null ? d.documentTemplateId : d.id,
                d.name, d.description, d.mandatory, mime, d.docType.name(), d.createdAt, d.updatedAt);
        return new DocumentDto(d.id, template, mime, d.filename, d.filesize, d.hasContent(), d.mandatory, content,
                execs.stream().map(this::execution).toList(), d.docType.name(), d.description, d.createdAt,
                d.updatedAt);
    }

    public ExecutionDto execution(RuleExecution e) {
        String description = null;
        try {
            description = json.readValue(e.ruleSnapshot, RuleDef.class).description();
        } catch (RuntimeException ignored) {
            // snapshot unreadable: leave the description out
        }
        return new ExecutionDto(e.id, e.ruleType, e.name, description, e.status.name(), remarks(e.remarks),
                e.executionStart, e.executionEnd);
    }

    public List<RemarkDto> remarks(String stored) {
        if (stored == null || stored.isBlank()) {
            return List.of();
        }
        try {
            return json.readValue(stored, new TypeReference<List<RemarkDto>>() { });
        } catch (RuntimeException e) {
            return List.of(new RemarkDto(null, stored, null));
        }
    }

    public String remarksJson(List<RemarkDto> remarks) {
        return remarks == null || remarks.isEmpty() ? null : json.writeValueAsString(remarks);
    }
}
