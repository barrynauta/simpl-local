package eu.simpl.onboarding.service;

import eu.simpl.onboarding.domain.DocumentTemplate;
import eu.simpl.onboarding.domain.DocumentTemplateRepository;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.MimeTypeRepository;
import eu.simpl.onboarding.domain.OnboardingRequestRepository;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.ParticipantTypeRepository;
import eu.simpl.onboarding.domain.Template;
import eu.simpl.onboarding.domain.TemplateRepository;
import eu.simpl.onboarding.domain.TimeUnitValue;
import eu.simpl.onboarding.domain.ValidationRuleEntity;
import eu.simpl.onboarding.domain.ValidationRuleRepository;
import eu.simpl.onboarding.error.ApiException;
import eu.simpl.onboarding.web.Dtos.DocumentTemplateInput;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeInput;
import eu.simpl.onboarding.web.Dtos.Ref;
import eu.simpl.onboarding.web.Dtos.TemplateDto;
import eu.simpl.onboarding.web.Dtos.TemplateInput;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Onboarding procedure templates with their document templates and identity attributes (D21). */
@Service
public class TemplateService {

    private static final Pattern DOC_NAME = Pattern.compile("^[a-zA-Z0-9 _\\-.@+,=]{1,50}$");
    private static final Pattern ATTRIBUTE_CODE = Pattern.compile("^[A-Za-z0-9_\\-.:]{1,255}$");
    static final String ONE_EIDAS =
            "There can be only one document template of type eIDAS for each onboarding template";

    private final TemplateRepository templates;
    private final DocumentTemplateRepository documentTemplates;
    private final ValidationRuleRepository rules;
    private final ParticipantTypeRepository participantTypes;
    private final MimeTypeRepository mimeTypes;
    private final OnboardingRequestRepository requests;
    private final ReferenceService reference;
    private final Mapper mapper;
    private final JsonMapper json;

    public TemplateService(TemplateRepository templates, DocumentTemplateRepository documentTemplates,
                           ValidationRuleRepository rules, ParticipantTypeRepository participantTypes,
                           MimeTypeRepository mimeTypes, OnboardingRequestRepository requests,
                           ReferenceService reference, Mapper mapper, JsonMapper json) {
        this.templates = templates;
        this.documentTemplates = documentTemplates;
        this.rules = rules;
        this.participantTypes = participantTypes;
        this.mimeTypes = mimeTypes;
        this.requests = requests;
        this.reference = reference;
        this.mapper = mapper;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public List<TemplateDto> list() {
        return templates.findAll().stream().sorted(Comparator.comparing(t -> t.createdAt))
                .map(this::toDto).toList();
    }

    /** Unknown id answers empty (204), as the contract says (CORRECTIONS). */
    @Transactional(readOnly = true)
    public Optional<TemplateDto> get(UUID id) {
        return templates.findById(id).map(this::toDto);
    }

    public Template find(UUID id) {
        return templates.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding template not found"));
    }

    private TemplateDto toDto(Template t) {
        return mapper.template(t, documentTemplates.findByTemplateIdOrderByPosition(t.id));
    }

    @Transactional
    public TemplateDto create(TemplateInput in) {
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        ParticipantType type = participantType(in.participantType());
        Template t = new Template();
        t.id = UUID.randomUUID();
        applyScalars(t, in, true);
        t.participantTypeId = type.id;
        List<DocumentTemplateInput> docs = Checks.required(in.documentTemplates(), "documentTemplates");
        Checks.required(in.identityAttributes(), "identityAttributes");
        t.identityAttributes = codes(in.identityAttributes());
        List<DocumentTemplate> built = buildDocuments(t.id, docs, List.of(), false);
        if (templates.findByParticipantTypeId(type.id).isPresent()) {
            throw ApiException.conflict("An onboarding template for participant type " + type.value + " already exists");
        }
        t.createdAt = Instant.now();
        t.updatedAt = t.createdAt;
        templates.save(t);
        documentTemplates.saveAll(built);
        return mapper.template(t, built);
    }

    @Transactional
    public TemplateDto update(UUID id, TemplateInput in) {
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        Template t = find(id);
        if (in.participantType() != null) {
            ParticipantType type = participantType(in.participantType());
            if (!type.id.equals(t.participantTypeId)) {
                templates.findByParticipantTypeId(type.id).ifPresent(o -> {
                    throw ApiException.conflict(
                            "An onboarding template for participant type " + type.value + " already exists");
                });
                t.participantTypeId = type.id;
            }
        }
        applyScalars(t, in, false);
        if (in.identityAttributes() != null) {
            t.identityAttributes = codes(in.identityAttributes());
        }
        List<DocumentTemplate> current = documentTemplates.findByTemplateIdOrderByPosition(id);
        List<DocumentTemplate> result = current;
        if (in.documentTemplates() != null) {
            List<DocumentTemplate> next = buildDocuments(id, in.documentTemplates(), current, true);
            Set<UUID> keep = next.stream().map(d -> d.id).collect(Collectors.toSet());
            Set<UUID> usedByRules = documentTemplatesUsedByRules(id);
            for (DocumentTemplate old : current) {
                if (!keep.contains(old.id)) {
                    if (usedByRules.contains(old.id)) {
                        throw ApiException.conflict("The document template " + old.name
                                + " is used by a validation rule and cannot be removed");
                    }
                    documentTemplates.delete(old);
                }
            }
            documentTemplates.flush();
            documentTemplates.saveAll(next);
            result = next;
        }
        t.updatedAt = Instant.now();
        return mapper.template(t, result);
    }

    @Transactional
    public void delete(UUID id) {
        Template t = find(id);
        if (requests.existsByTemplateId(id)) {
            throw ApiException.conflict("The onboarding template is used by onboarding requests and cannot be deleted");
        }
        rules.deleteByTemplateId(id);
        documentTemplates.deleteByTemplateId(id);
        templates.delete(t);
    }

    @Transactional(readOnly = true)
    public List<IdentityAttributeDto> identityAttributes(UUID id) {
        return mapper.identityAttributes(find(id).identityAttributes);
    }

    @Transactional
    public void setIdentityAttributes(UUID id, List<IdentityAttributeInput> in) {
        Template t = find(id);
        t.identityAttributes = codes(Checks.required(in, "identityAttributes"));
        t.updatedAt = Instant.now();
    }

    // ---------- helpers ----------

    private void applyScalars(Template t, TemplateInput in, boolean create) {
        if (create || in.description() != null) {
            t.description = Checks.text(in.description(), "description", 255);
        }
        if (create || in.expirationTimeframe() != null) {
            t.expirationTimeframe = Checks.timeframe(in.expirationTimeframe(), "expirationTimeframe");
        }
        if (create || in.expirationTimeframeTimeUnit() != null) {
            t.expirationUnit = Checks.enumValue(TimeUnitValue.class, in.expirationTimeframeTimeUnit(),
                    "expirationTimeframeTimeUnit");
        }
        if (in.applicationInstructions() != null || create) {
            t.applicationInstructions = Checks.optionalText(in.applicationInstructions(), "applicationInstructions", 2000);
        }
    }

    ParticipantType participantType(Ref ref) {
        Checks.required(ref, "participantType");
        Optional<ParticipantType> p = ref.id() != null ? participantTypes.findById(ref.id())
                : ref.value() != null ? participantTypes.findByValue(ref.value().trim()) : Optional.empty();
        if (ref.id() == null && ref.value() == null) {
            throw ApiException.badRequest("The field participantType.id is required");
        }
        return p.orElseThrow(() -> ApiException.badRequest("Invalid value for participantType"));
    }

    static List<String> codes(List<IdentityAttributeInput> in) {
        List<String> out = new ArrayList<>();
        for (IdentityAttributeInput a : in) {
            if (a == null || a.code() == null || !ATTRIBUTE_CODE.matcher(a.code().trim()).matches()) {
                throw ApiException.badRequest("Invalid value for identityAttributes.code");
            }
            String code = a.code().trim();
            if (!out.contains(code)) {
                out.add(code);
            }
        }
        return out;
    }

    private List<DocumentTemplate> buildDocuments(UUID templateId, List<DocumentTemplateInput> in,
                                                  List<DocumentTemplate> current, boolean update) {
        Map<UUID, DocumentTemplate> byId = current.stream().collect(Collectors.toMap(d -> d.id, d -> d));
        List<DocumentTemplate> out = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        int eidas = 0;
        int position = 0;
        Instant now = Instant.now();
        for (DocumentTemplateInput d : in) {
            if (d == null) {
                throw ApiException.badRequest("Invalid value for documentTemplates");
            }
            DocumentTemplate existing = d.id() == null ? null : byId.get(d.id());
            if (d.id() != null && existing == null) {
                throw ApiException.badRequest("Invalid value for documentTemplates.id");
            }
            if (d.id() != null && !seen.add(d.id())) {
                throw ApiException.badRequest("Invalid value for documentTemplates.id");
            }
            DocumentType type;
            if (existing == null) {
                // D21: POST of a template defaults a missing type to UPLOAD; a new entry in PUT must name it.
                if (d.type() == null && update) {
                    throw ApiException.badRequest("The field documentTemplates.type is required");
                }
                type = d.type() == null ? DocumentType.UPLOAD
                        : Checks.enumValue(DocumentType.class, d.type(), "documentTemplates.type");
            } else {
                type = d.type() == null ? existing.docType
                        : Checks.enumValue(DocumentType.class, d.type(), "documentTemplates.type");
                if (type != existing.docType) {
                    throw ApiException.badRequest("The document template type cannot be modified");
                }
            }
            if (type == DocumentType.EIDAS) {
                reference.requireEidasEnabled();
                eidas++;
            }
            String name = Checks.text(d.name(), "documentTemplates.name", 50);
            if (!DOC_NAME.matcher(name).matches()) {
                throw ApiException.badRequest("Invalid value for documentTemplates.name");
            }
            DocumentTemplate t = existing != null ? existing : new DocumentTemplate();
            if (existing == null) {
                t.id = UUID.randomUUID();
                t.templateId = templateId;
                t.createdAt = now;
            }
            t.name = name;
            t.description = Checks.text(d.description(), "documentTemplates.description", 255);
            t.mandatory = Checks.required(d.mandatory(), "documentTemplates.mandatory");
            Ref mime = Checks.required(d.mimeType(), "documentTemplates.mimeType");
            t.mimeTypeId = (mime.id() != null ? mimeTypes.findById(mime.id())
                    : mime.value() != null ? mimeTypes.findByValue(mime.value().trim()) : Optional.<eu.simpl.onboarding.domain.MimeType>empty())
                    .orElseThrow(() -> ApiException.badRequest("Invalid value for documentTemplates.mimeType")).id;
            t.docType = type;
            t.position = position++;
            t.updatedAt = now;
            out.add(t);
        }
        if (eidas > 1) {
            throw ApiException.conflict(ONE_EIDAS);
        }
        return out;
    }

    private Set<UUID> documentTemplatesUsedByRules(UUID templateId) {
        Set<UUID> used = new HashSet<>();
        for (ValidationRuleEntity r : rules.findByTemplateIdOrderByPosition(templateId)) {
            json.readValue(r.definition, RuleDef.class).collectDocumentTemplates(used);
        }
        return used;
    }
}
