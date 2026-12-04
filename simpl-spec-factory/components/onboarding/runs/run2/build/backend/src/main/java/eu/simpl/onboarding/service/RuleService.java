package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.RuleDto;
import eu.simpl.onboarding.api.Dtos.RuleListDto;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.Checks;
import eu.simpl.onboarding.domain.Enums.Condition;
import eu.simpl.onboarding.domain.Enums.DocumentType;
import eu.simpl.onboarding.domain.Enums.PersonType;
import eu.simpl.onboarding.domain.Enums.RuleType;
import eu.simpl.onboarding.domain.Enums.Strategy;
import eu.simpl.onboarding.domain.ReferenceData;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RuleEntity;
import eu.simpl.onboarding.persistence.TemplateEntity;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Body;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** Validation rules of a template (D8, D22, D24, D52). Composite children are stored as rules with a parent. */
@Service
public class RuleService {

    static final String TYPE_FIXED = "The rule type cannot be modified";
    private static final Pattern NOT_BLANK = Pattern.compile("\\S");
    private static final int MAX_DEPTH = 3;
    private static final Set<String> FIELDS = Set.of("id", "ruleType", "name", "description", "validSince", "validTo",
            "active", "documentTemplate", "forApproval", "required", "validationUri", "rules", "strategy",
            "eidasPersonType", "eidasAttribute", "eidasAttributeCondition", "eidasAttributeValue");
    private static final Set<String> READ_ONLY = Set.of("used", "creationTimestamp", "updateTimestamp");
    private static final Set<String> DT_REF_IGNORED = Set.of("name", "description", "mandatory", "mimeType", "type",
            "creationTimestamp", "updateTimestamp");
    private static final Set<String> EIDAS_REF_IGNORED = Set.of("uri", "friendlyName", "humanReadableName",
            "category", "personType", "value");
    private static final Map<String, String> SORT = Map.of("id", "id", "name", "name", "validSince", "validSince",
            "validTo", "validTo", "creationTimestamp", "createdAt", "updateTimestamp", "updatedAt",
            "ruleType", "ruleType");

    private final Repositories.Rules rules;
    private final Repositories.Templates templates;
    private final Repositories.DocumentTemplates documentTemplates;
    private final Repositories.Executions executions;
    private final Views views;
    private final BusinessLog log;
    private final OnboardingProperties props;

    public RuleService(Repositories.Rules rules, Repositories.Templates templates,
                       Repositories.DocumentTemplates documentTemplates, Repositories.Executions executions,
                       Views views, BusinessLog log, OnboardingProperties props) {
        this.rules = rules;
        this.templates = templates;
        this.documentTemplates = documentTemplates;
        this.executions = executions;
        this.views = views;
        this.log = log;
        this.props = props;
    }

    /** A parsed rule of the body, with its children. */
    record RuleInput(UUID id, RuleType type, String name, String description, Instant validSince, Instant validTo,
                     Boolean active, Boolean forApproval, Boolean required, UUID documentTemplateId,
                     String validationUri, Strategy strategy, PersonType personType, UUID eidasAttributeId,
                     Condition condition, String value, List<RuleInput> children) {

        boolean usesEidas() {
            return type == RuleType.EIDAS || children.stream().anyMatch(RuleInput::usesEidas);
        }
    }

    @Transactional(readOnly = true)
    public RuleListDto list(String templateId, String[] sort) {
        Sort order = Paging.sort(sort, "id,ASC", SORT);
        TemplateEntity t = template(templateId);
        List<RuleEntity> top = new ArrayList<>(rules.findByTemplateIdAndParentIdIsNull(t.getId()));
        top.sort(comparator(order));
        Context ctx = context(t.getId());
        return new RuleListDto(top.stream().map(r -> dto(r, ctx, true)).toList());
    }

    @Transactional(readOnly = true)
    public RuleDto get(String templateId, String ruleId) {
        UUID tid = Body.parseUuid(templateId, "onboardingProcedureTemplateId");
        UUID rid = Body.parseUuid(ruleId, "validationRuleId");
        TemplateEntity t = templates.findById(tid)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        RuleEntity r = topRule(t.getId(), rid);
        return dto(r, context(t.getId()), true);
    }

    @Transactional
    public RuleDto create(String templateId, JsonNode json, Caller caller) {
        UUID tid = Body.parseUuid(templateId, "onboardingProcedureTemplateId");
        RuleInput in = parse(Body.object(json), 1, true);
        TemplateEntity t = templates.findById(tid)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        Map<UUID, DocumentTemplateEntity> dts = documentTemplatesOf(t.getId());
        checkReferences(in, dts);
        checkFeature(List.of(in));
        RuleEntity saved = save(t.getId(), null, in, 0, MimeTypeService.now(), null);
        rules.flush();
        log.event(BusinessLog.RULE_CHANGED, caller.username()).put("change", "created").put("templateId", t.getId())
                .put("ruleId", saved.getId()).log();
        return dto(saved, context(t.getId()), true);
    }

    @Transactional
    public RuleDto update(String templateId, String ruleId, JsonNode json, Caller caller) {
        UUID tid = Body.parseUuid(templateId, "onboardingProcedureTemplateId");
        UUID rid = Body.parseUuid(ruleId, "validationRuleId");
        RuleInput in = parse(Body.object(json), 1, true);
        TemplateEntity t = templates.findById(tid)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        Map<UUID, DocumentTemplateEntity> dts = documentTemplatesOf(t.getId());
        checkReferences(in, dts);
        RuleEntity existing = topRule(t.getId(), rid);
        if (!existing.getRuleType().equals(in.type().name())) {
            throw ApiException.invalid(TYPE_FIXED);
        }
        checkFeature(List.of(in));
        Instant now = MimeTypeService.now();
        deleteChildren(existing.getId());
        RuleEntity saved = save(t.getId(), null, in, existing.getPosition(), now, existing);
        rules.flush();
        log.event(BusinessLog.RULE_CHANGED, caller.username()).put("change", "updated").put("templateId", t.getId())
                .put("ruleId", saved.getId()).log();
        return dto(saved, context(t.getId()), true);
    }

    @Transactional
    public RuleListDto replaceAll(String templateId, JsonNode json, Caller caller) {
        UUID tid = Body.parseUuid(templateId, "onboardingProcedureTemplateId");
        Body body = Body.object(json).allow(Set.of("content"), Set.of());
        List<JsonNode> items = body.list("content", true, 0, 100);
        List<RuleInput> inputs = new ArrayList<>();
        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < items.size(); i++) {
            RuleInput in = parse(Body.item(items.get(i), "content[" + i + "]"), 1, true);
            if (in.id() != null && !ids.add(in.id())) {
                throw ApiException.invalid("Validation rule " + in.id() + " is listed twice");
            }
            inputs.add(in);
        }
        TemplateEntity t = templates.findById(tid)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        Map<UUID, DocumentTemplateEntity> dts = documentTemplatesOf(t.getId());
        Map<UUID, RuleEntity> stored = new HashMap<>();
        rules.findByTemplateIdAndParentIdIsNull(t.getId()).forEach(r -> stored.put(r.getId(), r));
        for (RuleInput in : inputs) {
            checkReferences(in, dts);
            if (in.id() != null && !stored.containsKey(in.id())) {
                throw ApiException.invalid("Validation rule " + in.id() + " does not belong to this template");
            }
            if (in.id() != null && !stored.get(in.id()).getRuleType().equals(in.type().name())) {
                throw ApiException.invalid(TYPE_FIXED);
            }
        }
        List<UUID> removed = stored.keySet().stream().filter(k -> !ids.contains(k)).toList();
        if (!removed.isEmpty() && executions.existsBySourceRuleIdIn(removed)) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE,
                    "A validation rule that would be removed has been run on an onboarding request");
        }
        checkFeature(inputs);
        Instant now = MimeTypeService.now();
        for (UUID r : removed) {
            deleteChildren(r);
            rules.deleteById(r);
        }
        List<RuleEntity> saved = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            RuleInput in = inputs.get(i);
            RuleEntity existing = in.id() == null ? null : stored.get(in.id());
            if (existing != null) {
                deleteChildren(existing.getId());
            }
            saved.add(save(t.getId(), null, in, i, now, existing));
        }
        rules.flush();
        log.event(BusinessLog.RULE_CHANGED, caller.username()).put("change", "replaced").put("templateId", t.getId())
                .log();
        Context ctx = context(t.getId());
        return new RuleListDto(saved.stream().map(r -> dto(r, ctx, true)).toList());
    }

    @Transactional
    public void delete(String templateId, String ruleId, Caller caller) {
        UUID tid = Body.parseUuid(templateId, "onboardingProcedureTemplateId");
        UUID rid = Body.parseUuid(ruleId, "validationRuleId");
        TemplateEntity t = templates.findById(tid)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        RuleEntity r = topRule(t.getId(), rid);
        if (executions.existsBySourceRuleId(r.getId())) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE,
                    "The validation rule has been run on an onboarding request");
        }
        deleteChildren(r.getId());
        rules.delete(r);
        rules.flush();
        log.event(BusinessLog.RULE_CHANGED, caller.username()).put("change", "deleted").put("templateId", t.getId())
                .put("ruleId", r.getId()).log();
    }

    // ---- parsing ----

    static RuleInput parse(Body b, int depth, boolean top) {
        b.allow(FIELDS, READ_ONLY);
        RuleType type = b.enumValue("ruleType", RuleType.class, true);
        UUID id = b.uuid("id", false);
        String name = b.str("name", true, 1, 255);
        if (!NOT_BLANK.matcher(name).find()) {
            throw ApiException.invalid("Property '" + b.name("name") + "' must not be blank");
        }
        String description = b.str("description", true, 0, 500);
        Instant validSince = b.dateTime("validSince", true);
        Instant validTo = b.dateTime("validTo", false);
        if (validTo != null && !validTo.isAfter(validSince)) {
            throw ApiException.invalid("Property '" + b.name("validTo") + "' must be after validSince");
        }
        Boolean active = b.bool("active", top);
        Boolean forApproval = b.bool("forApproval", top);
        Boolean required = b.bool("required", top);
        UUID dtId = null;
        String uri = null;
        Strategy strategy = null;
        PersonType personType = null;
        UUID attributeId = null;
        Condition condition = null;
        String value = null;
        List<RuleInput> children = new ArrayList<>();
        if (type != RuleType.COMPOSITE) {
            Body dt = b.child("documentTemplate", true).allow(Set.of("id"), DT_REF_IGNORED);
            dtId = dt.uuid("id", true);
            refuse(b, "rules", "strategy");
        }
        switch (type) {
            case DOCUMENT_CONTENT_CHECK -> {
                uri = b.str("validationUri", true, 1, 2048);
                refuse(b, "eidasPersonType", "eidasAttribute", "eidasAttributeCondition", "eidasAttributeValue");
            }
            case DOCUMENT_PRESENCE_CHECK -> refuse(b, "validationUri", "eidasPersonType", "eidasAttribute",
                    "eidasAttributeCondition", "eidasAttributeValue");
            case EIDAS -> {
                refuse(b, "validationUri");
                personType = b.enumValue("eidasPersonType", PersonType.class, true);
                Body attr = b.child("eidasAttribute", true).allow(Set.of("id"), EIDAS_REF_IGNORED);
                attributeId = attr.uuid("id", true);
                condition = b.enumValue("eidasAttributeCondition", Condition.class, true);
                value = b.str("eidasAttributeValue", condition == Condition.CONTAINS, 1, 255);
                if (condition == Condition.IS_PRESENT) {
                    value = null;
                }
                ReferenceData.EidasAttribute a = ReferenceData.eidasAttribute(attributeId)
                        .orElseThrow(() -> ApiException.invalid("Unknown eIDAS attribute id"));
                if (a.personType() != personType) {
                    throw ApiException.invalid("The eIDAS attribute does not belong to eidasPersonType");
                }
            }
            case COMPOSITE -> {
                refuse(b, "documentTemplate", "validationUri", "eidasPersonType", "eidasAttribute",
                        "eidasAttributeCondition", "eidasAttributeValue");
                if (depth >= MAX_DEPTH) {
                    throw ApiException.invalid("Composite rules may be nested at most " + MAX_DEPTH + " levels deep");
                }
                strategy = b.enumValue("strategy", Strategy.class, false);
                if (strategy == null) {
                    strategy = Strategy.ALL;
                }
                List<JsonNode> items = b.list("rules", true, 2, 10);
                for (int i = 0; i < items.size(); i++) {
                    children.add(parse(Body.item(items.get(i), b.name("rules") + "[" + i + "]"), depth + 1, false));
                }
            }
            default -> throw new IllegalStateException();
        }
        return new RuleInput(id, type, name, description, validSince, validTo, active, forApproval, required, dtId,
                uri, strategy, personType, attributeId, condition, value, children);
    }

    private static void refuse(Body b, String... keys) {
        for (String k : keys) {
            if (b.has(k)) {
                throw ApiException.invalid("Property '" + b.name(k) + "' is not accepted for this rule type");
            }
        }
    }

    /** D5 step 6: unknown ids in the body, and D22 for the validationUri. */
    private void checkReferences(RuleInput in, Map<UUID, DocumentTemplateEntity> dts) {
        if (in.documentTemplateId() != null) {
            DocumentTemplateEntity dt = dts.get(in.documentTemplateId());
            if (dt == null) {
                throw ApiException.invalid("Document template " + in.documentTemplateId()
                        + " does not belong to this template");
            }
            if (in.type() == RuleType.EIDAS && !DocumentType.EIDAS.name().equals(dt.getType())) {
                throw ApiException.invalid("An eIDAS rule needs a document template of type EIDAS");
            }
            if (in.type() == RuleType.DOCUMENT_CONTENT_CHECK && DocumentType.EIDAS.name().equals(dt.getType())) {
                throw ApiException.invalid("A content check rule needs a document template of type UPLOAD");
            }
        }
        if (in.type() == RuleType.DOCUMENT_CONTENT_CHECK
                && !Checks.validationUriAllowed(in.validationUri(), props.allowedValidationHosts())) {
            throw ApiException.invalid("Property 'validationUri' must be an https URI without user information"
                    + " on an allowed host");
        }
        in.children().forEach(c -> checkReferences(c, dts));
    }

    private void checkFeature(List<RuleInput> inputs) {
        if (!props.eidasEnabled() && inputs.stream().anyMatch(RuleInput::usesEidas)) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, TemplateService.EIDAS_DISABLED);
        }
    }

    // ---- storage ----

    private RuleEntity save(UUID templateId, UUID parentId, RuleInput in, int position, Instant now,
                            RuleEntity existing) {
        RuleEntity r = existing != null ? existing : new RuleEntity();
        if (existing == null) {
            r.setId(UUID.randomUUID());
            r.setCreatedAt(now);
        }
        r.setTemplateId(templateId);
        r.setParentId(parentId);
        r.setPosition(position);
        r.setRuleType(in.type().name());
        r.setName(in.name());
        r.setDescription(in.description());
        r.setValidSince(in.validSince());
        r.setValidTo(in.validTo());
        r.setActive(in.active());
        r.setForApproval(in.forApproval());
        r.setRequired(in.required());
        r.setDocumentTemplateId(in.documentTemplateId());
        r.setValidationUri(in.validationUri());
        r.setStrategy(in.strategy() == null ? null : in.strategy().name());
        r.setEidasPersonType(in.personType() == null ? null : in.personType().name());
        r.setEidasAttributeId(in.eidasAttributeId());
        r.setEidasCondition(in.condition() == null ? null : in.condition().name());
        r.setEidasValue(in.value());
        r.setUpdatedAt(now);
        rules.save(r);
        for (int i = 0; i < in.children().size(); i++) {
            save(templateId, r.getId(), in.children().get(i), i, now, null);
        }
        return r;
    }

    private void deleteChildren(UUID parentId) {
        for (RuleEntity c : rules.findByParentIdOrderByPositionAsc(parentId)) {
            deleteChildren(c.getId());
            rules.delete(c);
        }
        rules.flush();
    }

    // ---- reading ----

    private record Context(Map<UUID, DocumentTemplateEntity> dts, Map<UUID, MimeTypeEntity> mimes) {
    }

    private Context context(UUID templateId) {
        Map<UUID, DocumentTemplateEntity> dts = documentTemplatesOf(templateId);
        Map<UUID, MimeTypeEntity> mimes = views.mimeTypes(dts.values().stream()
                .map(DocumentTemplateEntity::getMimeTypeId).toList());
        return new Context(dts, mimes);
    }

    private RuleDto dto(RuleEntity r, Context ctx, boolean top) {
        DocumentTemplateEntity dt = r.getDocumentTemplateId() == null ? null : ctx.dts().get(r.getDocumentTemplateId());
        List<RuleDto> children = null;
        if (RuleType.COMPOSITE.name().equals(r.getRuleType())) {
            children = rules.findByParentIdOrderByPositionAsc(r.getId()).stream().map(c -> dto(c, ctx, false))
                    .toList();
        }
        Boolean used = top ? executions.existsBySourceRuleId(r.getId()) : null;
        return new RuleDto(r.getId(), r.getRuleType(), r.getName(), r.getDescription(), r.getValidSince(),
                r.getValidTo(), r.getActive(),
                dt == null ? null : Views.documentTemplate(dt, ctx.mimes().get(dt.getMimeTypeId())),
                r.getForApproval(), r.getRequired(), used, r.getValidationUri(), children, r.getStrategy(),
                r.getEidasPersonType(),
                r.getEidasAttributeId() == null ? null : ReferenceData.eidasAttribute(r.getEidasAttributeId())
                        .map(a -> Views.eidasAttribute(a, null)).orElse(null),
                r.getEidasCondition(), r.getEidasValue(), r.getCreatedAt(), r.getUpdatedAt());
    }

    private Map<UUID, DocumentTemplateEntity> documentTemplatesOf(UUID templateId) {
        Map<UUID, DocumentTemplateEntity> out = new HashMap<>();
        documentTemplates.findByTemplateIdOrderByPositionAsc(templateId).forEach(d -> out.put(d.getId(), d));
        return out;
    }

    private TemplateEntity template(String id) {
        UUID tid = Body.parseUuid(id, "onboardingProcedureTemplateId");
        return templates.findById(tid)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
    }

    private RuleEntity topRule(UUID templateId, UUID ruleId) {
        return rules.findById(ruleId)
                .filter(r -> r.getTemplateId().equals(templateId) && r.getParentId() == null)
                .orElseThrow(() -> ApiException.notFound("Validation rule not found"));
    }

    private static Comparator<RuleEntity> comparator(Sort sort) {
        Comparator<RuleEntity> c = null;
        for (Sort.Order o : sort) {
            Comparator<RuleEntity> next = Comparator.comparing(r -> key(r, o.getProperty()),
                    Comparator.nullsLast(Comparator.naturalOrder()));
            if (o.isDescending()) {
                next = next.reversed();
            }
            c = c == null ? next : c.thenComparing(next);
        }
        return c;
    }

    @SuppressWarnings({"rawtypes"})
    private static Comparable key(RuleEntity r, String property) {
        return switch (property) {
            case "name" -> r.getName();
            case "validSince" -> r.getValidSince();
            case "validTo" -> r.getValidTo();
            case "createdAt" -> r.getCreatedAt();
            case "updatedAt" -> r.getUpdatedAt();
            case "ruleType" -> r.getRuleType();
            default -> r.getId().toString();
        };
    }
}
