package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.TemplateDto;
import eu.simpl.onboarding.client.ExternalClients.SapClient;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.Enums;
import eu.simpl.onboarding.domain.Enums.DocumentType;
import eu.simpl.onboarding.domain.Enums.ParticipantTypeValue;
import eu.simpl.onboarding.domain.Enums.TimeUnit;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RuleEntity;
import eu.simpl.onboarding.persistence.TemplateEntity;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Body;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** Onboarding procedure templates (D21, D24, D57, D73). */
@Service
public class TemplateService {

    static final Pattern DOC_NAME = Pattern.compile("^[a-zA-Z0-9 _\\-.@+,=]*[a-zA-Z0-9_\\-.@+,=][a-zA-Z0-9 _\\-.@+,=]*$");
    public static final String EIDAS_DISABLED = "eIDAS Login feature disabled";
    static final String ONE_EIDAS = "There can be only one document template of type eIDAS for each onboarding template";

    private static final Set<String> TEMPLATE_FIELDS = Set.of("participantType", "description", "documentTemplates",
            "identityAttributes", "expirationTimeframe", "expirationTimeframeTimeUnit", "applicationInstructions");
    private static final Set<String> TEMPLATE_READ_ONLY = Set.of("id", "creationTimestamp", "updateTimestamp");
    private static final Set<String> DT_FIELDS = Set.of("id", "name", "description", "mandatory", "mimeType", "type");
    private static final Set<String> DT_READ_ONLY = Set.of("creationTimestamp", "updateTimestamp");

    private final Repositories.Templates templates;
    private final Repositories.DocumentTemplates documentTemplates;
    private final Repositories.Rules rules;
    private final Repositories.Requests requests;
    private final Repositories.MimeTypes mimeTypes;
    private final SapClient sap;
    private final Views views;
    private final BusinessLog log;
    private final OnboardingProperties props;

    public TemplateService(Repositories.Templates templates, Repositories.DocumentTemplates documentTemplates,
                           Repositories.Rules rules, Repositories.Requests requests, Repositories.MimeTypes mimeTypes,
                           SapClient sap, Views views, BusinessLog log, OnboardingProperties props) {
        this.templates = templates;
        this.documentTemplates = documentTemplates;
        this.rules = rules;
        this.requests = requests;
        this.mimeTypes = mimeTypes;
        this.sap = sap;
        this.views = views;
        this.log = log;
        this.props = props;
    }

    /** A parsed document template item of the body. */
    record DtInput(UUID id, String name, String description, boolean mandatory, UUID mimeTypeId, DocumentType type) {
    }

    /** A parsed template body. */
    record TemplateInput(ParticipantTypeValue participantType, String description, List<DtInput> documentTemplates,
                         List<String> identityAttributes, long expirationTimeframe, TimeUnit unit,
                         String applicationInstructions) {
    }

    @Transactional(readOnly = true)
    public List<TemplateDto> list() {
        return templates.findAllByOrderByParticipantTypeAsc().stream().map(views::template).toList();
    }

    @Transactional(readOnly = true)
    public TemplateDto get(String id) {
        return views.template(find(id));
    }

    @Transactional
    public TemplateDto create(JsonNode json, Caller caller) {
        TemplateInput in = parse(json);
        checkMimeTypes(in);
        checkCodes(in.identityAttributes());
        if (templates.findByParticipantType(in.participantType().name()).isPresent()) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE,
                    "An onboarding procedure template already exists for this participant type");
        }
        List<DocumentType> types = in.documentTemplates().stream()
                .map(d -> d.type() == null ? DocumentType.UPLOAD : d.type()).toList();
        checkEidas(types);
        TemplateEntity t = new TemplateEntity();
        Instant now = MimeTypeService.now();
        t.setId(UUID.randomUUID());
        t.setCreatedAt(now);
        apply(t, in, now);
        templates.save(t);
        int pos = 0;
        for (DtInput d : in.documentTemplates()) {
            documentTemplates.save(newDocumentTemplate(t.getId(), d, d.type() == null ? DocumentType.UPLOAD : d.type(),
                    pos++, now));
        }
        templates.flush();
        log.event(BusinessLog.TEMPLATE_CHANGED, caller.username()).put("change", "created")
                .put("templateId", t.getId()).log();
        return views.template(t);
    }

    @Transactional
    public TemplateDto update(String id, JsonNode json, Caller caller) {
        UUID templateId = Body.parseUuid(id, "onboardingProcedureTemplateId");
        TemplateInput in = parse(json);
        checkMimeTypes(in);
        checkCodes(in.identityAttributes());
        TemplateEntity t = templates.findById(templateId)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        Map<UUID, DocumentTemplateEntity> stored = new HashMap<>();
        documentTemplates.findByTemplateIdOrderByPositionAsc(templateId).forEach(d -> stored.put(d.getId(), d));
        List<DocumentType> types = new ArrayList<>();
        for (DtInput d : in.documentTemplates()) {
            if (d.id() != null && !stored.containsKey(d.id())) {
                throw ApiException.invalid("Document template " + d.id() + " does not belong to this template");
            }
            if (d.id() == null && d.type() == null) {
                throw ApiException.invalid("Property 'type' is required for a new document template");
            }
            types.add(d.type() != null ? d.type() : DocumentType.valueOf(stored.get(d.id()).getType()));
        }
        templates.findByParticipantType(in.participantType().name()).filter(o -> !o.getId().equals(templateId))
                .ifPresent(o -> {
                    throw new ApiException(ProblemType.DUPLICATE_RESOURCE,
                            "An onboarding procedure template already exists for this participant type");
                });
        checkEidas(types);
        Set<UUID> kept = new HashSet<>();
        in.documentTemplates().stream().map(DtInput::id).filter(x -> x != null).forEach(kept::add);
        for (UUID removed : stored.keySet()) {
            if (!kept.contains(removed) && rules.existsByDocumentTemplateId(removed)) {
                throw new ApiException(ProblemType.RESOURCE_IN_USE,
                        "A document template that a validation rule uses cannot be removed");
            }
        }
        Instant now = MimeTypeService.now();
        apply(t, in, now);
        stored.keySet().stream().filter(k -> !kept.contains(k)).forEach(documentTemplates::deleteById);
        int pos = 0;
        for (int i = 0; i < in.documentTemplates().size(); i++) {
            DtInput d = in.documentTemplates().get(i);
            if (d.id() == null) {
                documentTemplates.save(newDocumentTemplate(templateId, d, types.get(i), pos++, now));
            } else {
                DocumentTemplateEntity e = stored.get(d.id());
                e.setName(d.name());
                e.setDescription(d.description());
                e.setMandatory(d.mandatory());
                e.setMimeTypeId(d.mimeTypeId());
                e.setType(types.get(i).name());
                e.setPosition(pos++);
                e.setUpdatedAt(now);
            }
        }
        templates.flush();
        log.event(BusinessLog.TEMPLATE_CHANGED, caller.username()).put("change", "updated")
                .put("templateId", t.getId()).log();
        return views.template(t);
    }

    @Transactional
    public void delete(String id, Caller caller) {
        TemplateEntity t = find(id);
        if (requests.existsByTemplateId(t.getId())) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE,
                    "The onboarding procedure template is used by an onboarding request");
        }
        List<RuleEntity> all = rules.findByTemplateId(t.getId());
        all.stream().filter(r -> r.getParentId() != null).forEach(rules::delete);
        rules.flush();
        all.stream().filter(r -> r.getParentId() == null).forEach(rules::delete);
        documentTemplates.deleteAll(documentTemplates.findByTemplateIdOrderByPositionAsc(t.getId()));
        templates.delete(t);
        templates.flush();
        log.event(BusinessLog.TEMPLATE_CHANGED, caller.username()).put("change", "deleted")
                .put("templateId", t.getId()).log();
    }

    @Transactional(readOnly = true)
    public List<IdentityAttributeDto> identityAttributes(String id) {
        return find(id).getIdentityAttributes().stream().map(IdentityAttributeDto::new).toList();
    }

    @Transactional
    public void replaceIdentityAttributes(String id, JsonNode json, Caller caller) {
        UUID templateId = Body.parseUuid(id, "onboardingProcedureTemplateId");
        List<String> codes = codes(json);
        checkCodes(codes);
        TemplateEntity t = templates.findById(templateId)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        t.getIdentityAttributes().clear();
        t.getIdentityAttributes().addAll(codes);
        t.setUpdatedAt(MimeTypeService.now());
        templates.flush();
        log.event(BusinessLog.IDENTITY_ATTRIBUTES_CHANGED, caller.username()).put("templateId", templateId).log();
    }

    TemplateEntity find(String id) {
        UUID templateId = Body.parseUuid(id, "onboardingProcedureTemplateId");
        return templates.findById(templateId)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
    }

    /** A bare array of {code} items (D16: at most 100); duplicates are kept once, in order. */
    public static List<String> codes(JsonNode json) {
        List<JsonNode> items = Body.array(json, 100);
        Set<String> out = new LinkedHashSet<>();
        for (int i = 0; i < items.size(); i++) {
            Body item = Body.item(items.get(i), "[" + i + "]").allow(Set.of("code"), Set.of());
            out.add(item.str("code", true, 1, 255));
        }
        return new ArrayList<>(out);
    }

    /** D73: every code must be in the Security Attributes Provider catalogue. */
    void checkCodes(List<String> codes) {
        if (codes.isEmpty()) {
            return;
        }
        List<String> unknown = sap.unknownCodes(codes);
        if (!unknown.isEmpty()) {
            throw ApiException.invalid("Unknown identity attribute code: " + unknown.get(0));
        }
    }

    private void checkMimeTypes(TemplateInput in) {
        Set<UUID> ids = new HashSet<>();
        in.documentTemplates().forEach(d -> ids.add(d.mimeTypeId()));
        Set<UUID> found = new HashSet<>();
        mimeTypes.findAllById(ids).forEach(m -> found.add(m.getId()));
        for (UUID id : ids) {
            if (!found.contains(id)) {
                throw ApiException.invalid("Unknown MIME type id " + id);
            }
        }
    }

    /** D24 then D21, both at D5 step 8. */
    private void checkEidas(List<DocumentType> types) {
        long eidas = types.stream().filter(t -> t == DocumentType.EIDAS).count();
        if (eidas > 0 && !props.eidasEnabled()) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, EIDAS_DISABLED);
        }
        if (eidas > 1) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, ONE_EIDAS);
        }
    }

    private static void apply(TemplateEntity t, TemplateInput in, Instant now) {
        t.setParticipantType(in.participantType().name());
        t.setDescription(in.description());
        t.setExpirationTimeframe((int) in.expirationTimeframe());
        t.setExpirationUnit(in.unit().name());
        t.setApplicationInstructions(in.applicationInstructions());
        t.getIdentityAttributes().clear();
        t.getIdentityAttributes().addAll(in.identityAttributes());
        t.setUpdatedAt(now);
    }

    private static DocumentTemplateEntity newDocumentTemplate(UUID templateId, DtInput d, DocumentType type, int pos,
                                                              Instant now) {
        DocumentTemplateEntity e = new DocumentTemplateEntity();
        e.setId(UUID.randomUUID());
        e.setTemplateId(templateId);
        e.setName(d.name());
        e.setDescription(d.description());
        e.setMandatory(d.mandatory());
        e.setMimeTypeId(d.mimeTypeId());
        e.setType(type.name());
        e.setPosition(pos);
        e.setCreatedAt(now);
        e.setUpdatedAt(now);
        return e;
    }

    static TemplateInput parse(JsonNode json) {
        Body body = Body.object(json).allow(TEMPLATE_FIELDS, TEMPLATE_READ_ONLY);
        Body pt = body.child("participantType", true).allow(Set.of("id"), Set.of("label", "value"));
        UUID ptId = pt.uuid("id", true);
        ParticipantTypeValue type = ParticipantTypeValue.byId(ptId)
                .orElseThrow(() -> ApiException.invalid("Unknown participant type id " + ptId));
        String description = body.str("description", false, 0, 255);
        List<JsonNode> dts = body.list("documentTemplates", true, 0, 50);
        List<DtInput> docs = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        for (int i = 0; i < dts.size(); i++) {
            DtInput d = documentTemplate(Body.item(dts.get(i), "documentTemplates[" + i + "]"));
            if (d.id() != null && !seen.add(d.id())) {
                throw ApiException.invalid("Document template " + d.id() + " is listed twice");
            }
            docs.add(d);
        }
        List<JsonNode> attrs = body.list("identityAttributes", true, 0, 100);
        Set<String> codes = new LinkedHashSet<>();
        for (int i = 0; i < attrs.size(); i++) {
            Body a = Body.item(attrs.get(i), "identityAttributes[" + i + "]").allow(Set.of("code"), Set.of());
            codes.add(a.str("code", true, 1, 255));
        }
        long timeframe = body.integer("expirationTimeframe", true, 1, 1000);
        TimeUnit unit = body.enumValue("expirationTimeframeTimeUnit", TimeUnit.class, true);
        String instructions = body.plainText("applicationInstructions", false, 0, 2000);
        if (instructions != null && instructions.isBlank()) {
            instructions = null;
        }
        return new TemplateInput(type, description, docs, new ArrayList<>(codes), timeframe, unit, instructions);
    }

    private static DtInput documentTemplate(Body d) {
        d.allow(DT_FIELDS, DT_READ_ONLY);
        UUID id = d.uuid("id", false);
        String name = d.str("name", true, 1, 50);
        if (!DOC_NAME.matcher(name).matches()) {
            throw ApiException.invalid("Property '" + d.name("name") + "' has characters that are not allowed");
        }
        String description = d.str("description", true, 0, 255);
        boolean mandatory = d.bool("mandatory", true);
        Body mime = d.child("mimeType", true).allow(Set.of("id"), Set.of("value"));
        UUID mimeTypeId = mime.uuid("id", true);
        DocumentType type = d.enumValue("type", DocumentType.class, false);
        return new DtInput(id, name, description, mandatory, mimeTypeId, type);
    }

    /** Exposed for the rule service: is the value a known enum constant. */
    static <E extends Enum<E>> boolean known(Class<E> type, String value) {
        return Enums.parse(type, value).isPresent();
    }
}
