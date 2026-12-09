package eu.simpl.onboarding.service;

import eu.simpl.onboarding.domain.DocumentTemplate;
import eu.simpl.onboarding.domain.DocumentTemplateRepository;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.MimeType;
import eu.simpl.onboarding.domain.RuleExecutionRepository;
import eu.simpl.onboarding.domain.ValidationRuleEntity;
import eu.simpl.onboarding.domain.ValidationRuleRepository;
import eu.simpl.onboarding.error.ApiException;
import eu.simpl.onboarding.web.Dtos.RuleDto;
import eu.simpl.onboarding.web.Dtos.RuleInput;
import eu.simpl.onboarding.web.Dtos.RuleList;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Validation rules of a template: presence, content, composite and eIDAS rules (D8, D24, D52). */
@Service
public class RuleService {

    private static final List<String> TYPES = List.of(RuleDef.PRESENCE, RuleDef.CONTENT, RuleDef.COMPOSITE,
            RuleDef.EIDAS);

    private final TemplateService templates;
    private final ValidationRuleRepository rules;
    private final DocumentTemplateRepository documentTemplates;
    private final RuleExecutionRepository executions;
    private final ReferenceService reference;
    private final Mapper mapper;
    private final JsonMapper json;

    public RuleService(TemplateService templates, ValidationRuleRepository rules,
                       DocumentTemplateRepository documentTemplates, RuleExecutionRepository executions,
                       ReferenceService reference, Mapper mapper, JsonMapper json) {
        this.templates = templates;
        this.rules = rules;
        this.documentTemplates = documentTemplates;
        this.executions = executions;
        this.reference = reference;
        this.mapper = mapper;
        this.json = json;
    }

    public RuleDef read(ValidationRuleEntity e) {
        return json.readValue(e.definition, RuleDef.class);
    }

    @Transactional(readOnly = true)
    public RuleList list(UUID templateId, List<String> sort) {
        templates.find(templateId);
        List<ValidationRuleEntity> all = rules.findByTemplateIdOrderByPosition(templateId);
        Comparator<ValidationRuleEntity> order = comparator(sort);
        if (order != null) {
            all = all.stream().sorted(order).toList();
        }
        return new RuleList(toDtos(templateId, all));
    }

    @Transactional(readOnly = true)
    public RuleDto get(UUID templateId, UUID ruleId) {
        templates.find(templateId);
        return toDtos(templateId, List.of(find(templateId, ruleId))).getFirst();
    }

    @Transactional
    public RuleDto create(UUID templateId, RuleInput in) {
        templates.find(templateId);
        Context ctx = context(templateId);
        RuleDef def = build(in, null, ctx, true);
        ValidationRuleEntity e = new ValidationRuleEntity();
        e.id = def.id();
        e.templateId = templateId;
        e.position = rules.findByTemplateIdOrderByPosition(templateId).size();
        store(e, def);
        rules.save(e);
        return toDtos(templateId, List.of(e)).getFirst();
    }

    @Transactional
    public RuleDto update(UUID templateId, UUID ruleId, RuleInput in) {
        templates.find(templateId);
        ValidationRuleEntity e = find(templateId, ruleId);
        RuleDef before = read(e);
        if (in != null && in.ruleType() != null && !in.ruleType().equals(before.ruleType())) {
            throw ApiException.badRequest("The rule type cannot be modified");
        }
        RuleDef def = build(in, before, context(templateId), true);
        store(e, def);
        return toDtos(templateId, List.of(e)).getFirst();
    }

    @Transactional
    public void delete(UUID templateId, UUID ruleId) {
        templates.find(templateId);
        rules.delete(find(templateId, ruleId));
    }

    /** D52: replaces the whole list; rules with an id are updated, without an id created, others deleted. */
    @Transactional
    public RuleList replace(UUID templateId, List<RuleInput> in) {
        templates.find(templateId);
        Checks.required(in, "content");
        Context ctx = context(templateId);
        Map<UUID, ValidationRuleEntity> existing = rules.findByTemplateIdOrderByPosition(templateId).stream()
                .collect(Collectors.toMap(r -> r.id, Function.identity()));
        List<ValidationRuleEntity> result = new ArrayList<>();
        Set<UUID> kept = new HashSet<>();
        int position = 0;
        for (RuleInput r : in) {
            if (r == null) {
                throw ApiException.badRequest("Invalid value for content");
            }
            ValidationRuleEntity e = r.id() == null ? null : existing.get(r.id());
            if (r.id() != null && e == null) {
                throw ApiException.badRequest("Invalid value for content.id");
            }
            if (e != null && !kept.add(e.id)) {
                throw ApiException.badRequest("Invalid value for content.id");
            }
            RuleDef before = e == null ? null : read(e);
            if (before != null && r.ruleType() != null && !r.ruleType().equals(before.ruleType())) {
                throw ApiException.badRequest("The rule type cannot be modified");
            }
            RuleDef def = build(r, before, ctx, true);
            if (e == null) {
                e = new ValidationRuleEntity();
                e.id = def.id();
                e.templateId = templateId;
            }
            e.position = position++;
            store(e, def);
            result.add(e);
        }
        for (ValidationRuleEntity old : existing.values()) {
            if (!kept.contains(old.id)) {
                rules.delete(old);
            }
        }
        rules.flush();
        rules.saveAll(result);
        return new RuleList(toDtos(templateId, result));
    }

    // ---------- building and checking ----------

    private record Context(Map<UUID, DocumentTemplate> documents) {
    }

    private Context context(UUID templateId) {
        return new Context(documentTemplates.findByTemplateIdOrderByPosition(templateId).stream()
                .collect(Collectors.toMap(d -> d.id, Function.identity())));
    }

    private RuleDef build(RuleInput in, RuleDef before, Context ctx, boolean topLevel) {
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        String type = before != null ? before.ruleType() : in.ruleType();
        if (type == null || !TYPES.contains(type)) {
            throw ApiException.badRequest(type == null ? "The field ruleType is required" : "Invalid value for ruleType");
        }
        if (RuleDef.EIDAS.equals(type)) {
            reference.requireEidasEnabled();
        }
        String name = Checks.text(in.name(), "name", 255);
        String description = Checks.text(in.description(), "description", 500);
        Instant since = Checks.instant(Checks.required(in.validSince(), "validSince"), "validSince");
        Instant to = Checks.instant(in.validTo(), "validTo");
        if (since == null) {
            throw ApiException.badRequest("The field validSince is required");
        }
        if (to != null && to.isBefore(since)) {
            throw ApiException.badRequest("The field validTo must not be before validSince");
        }
        Boolean active = in.active();
        Boolean forApproval = in.forApproval();
        Boolean required = in.required();
        if (topLevel) {
            Checks.required(active, "active");
            Checks.required(forApproval, "forApproval");
            Checks.required(required, "required");
        }
        UUID docId = null;
        String uri = null;
        List<RuleDef> children = null;
        String strategy = null;
        String personType = null;
        UUID attributeId = null;
        String condition = null;
        String conditionValue = null;
        switch (type) {
            case RuleDef.PRESENCE -> docId = document(in, ctx, false).id;
            case RuleDef.CONTENT -> {
                docId = document(in, ctx, false).id;
                uri = validationUri(in.validationUri());
            }
            case RuleDef.EIDAS -> {
                docId = document(in, ctx, true).id;
                personType = Checks.enumValue(PersonType.class, in.eidasPersonType(), "eidasPersonType").name();
                if (in.eidasAttribute() == null || in.eidasAttribute().id() == null) {
                    throw ApiException.badRequest("The field eidasAttribute is required");
                }
                EidasCatalogue.Entry entry = EidasCatalogue.byId(in.eidasAttribute().id())
                        .orElseThrow(() -> ApiException.badRequest("Invalid value for eidasAttribute"));
                if (!entry.personType().equals(personType)) {
                    throw ApiException.badRequest("The eIDAS attribute does not belong to the person type " + personType);
                }
                attributeId = entry.id();
                condition = Checks.enumValue(Condition.class, in.eidasAttributeCondition(),
                        "eidasAttributeCondition").name();
                if (Condition.CONTAINS.name().equals(condition)) {
                    conditionValue = Checks.text(in.eidasAttributeValue(), "eidasAttributeValue", 255);
                } else {
                    conditionValue = Checks.optionalText(in.eidasAttributeValue(), "eidasAttributeValue", 255);
                }
            }
            case RuleDef.COMPOSITE -> {
                strategy = Checks.enumValue(Strategy.class, in.strategy(), "strategy").name();
                List<RuleInput> kids = in.rules();
                if (kids == null || kids.size() < 2) {
                    throw ApiException.badRequest("A composite rule needs at least two child rules");
                }
                List<RuleDef> beforeKids = before == null ? List.of() : before.children();
                children = new ArrayList<>();
                for (RuleInput k : kids) {
                    RuleDef prev = k == null || k.id() == null ? null
                            : beforeKids.stream().filter(b -> b.id().equals(k.id())).findFirst().orElse(null);
                    if (prev != null && k.ruleType() != null && !k.ruleType().equals(prev.ruleType())) {
                        throw ApiException.badRequest("The rule type cannot be modified");
                    }
                    children.add(build(k, prev, ctx, false));
                }
            }
            default -> throw ApiException.badRequest("Invalid value for ruleType");
        }
        Instant now = Instant.now();
        UUID id = before != null ? before.id() : UUID.randomUUID();
        return new RuleDef(id, type, name, description, in.validSince().trim(),
                in.validTo() == null || in.validTo().isBlank() ? null : in.validTo().trim(),
                active, docId, forApproval, required, uri, children, strategy, personType, attributeId, condition,
                conditionValue, before != null ? before.createdAt() : now, now);
    }

    private DocumentTemplate document(RuleInput in, Context ctx, boolean eidas) {
        if (in.documentTemplate() == null || in.documentTemplate().id() == null) {
            throw ApiException.badRequest("The field documentTemplate is required");
        }
        DocumentTemplate d = ctx.documents().get(in.documentTemplate().id());
        if (d == null) {
            throw ApiException.badRequest("Invalid value for documentTemplate");
        }
        if (eidas && d.docType != DocumentType.EIDAS) {
            throw ApiException.badRequest("An eIDAS rule needs a document template of type eIDAS");
        }
        return d;
    }

    private static String validationUri(String value) {
        String v = Checks.text(value, "validationUri", 2000);
        try {
            URI u = new URI(v);
            String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase(Locale.ROOT);
            if (!(scheme.equals("http") || scheme.equals("https")) || u.getHost() == null) {
                throw ApiException.badRequest("Invalid value for validationUri");
            }
        } catch (java.net.URISyntaxException e) {
            throw ApiException.badRequest("Invalid value for validationUri");
        }
        return v;
    }

    private void store(ValidationRuleEntity e, RuleDef def) {
        e.ruleType = def.ruleType();
        e.name = def.name();
        e.definition = json.writeValueAsString(def);
        e.createdAt = def.createdAt();
        e.updatedAt = def.updatedAt();
    }

    private ValidationRuleEntity find(UUID templateId, UUID ruleId) {
        return rules.findById(ruleId).filter(r -> r.templateId.equals(templateId))
                .orElseThrow(() -> ApiException.notFound("Validation rule not found"));
    }

    private List<RuleDto> toDtos(UUID templateId, List<ValidationRuleEntity> list) {
        List<DocumentTemplate> docs = documentTemplates.findByTemplateIdOrderByPosition(templateId);
        Map<UUID, DocumentTemplate> byId = docs.stream().collect(Collectors.toMap(d -> d.id, Function.identity()));
        Map<UUID, MimeType> mimes = mapper.mimeTypesById(docs.stream().map(d -> d.mimeTypeId).toList());
        return list.stream().map(e -> mapper.rule(read(e), byId, mimes, executions.existsByRuleId(e.id))).toList();
    }

    private static Comparator<ValidationRuleEntity> comparator(List<String> sort) {
        if (sort == null || sort.isEmpty()) {
            return null;
        }
        List<String> parts = sort.size() == 2 && !sort.get(1).contains(",")
                && List.of("ASC", "DESC").contains(sort.get(1).trim().toUpperCase(Locale.ROOT))
                ? List.of(sort.get(0) + "," + sort.get(1)) : sort;
        Comparator<ValidationRuleEntity> result = null;
        for (String s : parts) {
            String[] p = s.split(",");
            Comparator<ValidationRuleEntity> c = switch (p[0].trim()) {
                case "id" -> Comparator.comparing(r -> r.id.toString());
                case "name" -> Comparator.comparing(r -> r.name);
                case "ruleType" -> Comparator.comparing(r -> r.ruleType);
                case "creationTimestamp", "createdAt" -> Comparator.comparing(r -> r.createdAt);
                case "updateTimestamp", "updatedAt" -> Comparator.comparing(r -> r.updatedAt);
                case "position" -> Comparator.comparingInt(r -> r.position);
                default -> throw ApiException.badRequest("Invalid value for sort");
            };
            if (p.length > 1) {
                String dir = p[1].trim().toUpperCase(Locale.ROOT);
                if (dir.equals("DESC")) {
                    c = c.reversed();
                } else if (!dir.equals("ASC")) {
                    throw ApiException.badRequest("Invalid value for sort");
                }
            }
            result = result == null ? c : result.thenComparing(c);
        }
        return result;
    }

    enum PersonType { NATURAL_PERSON, LEGAL_PERSON }

    enum Condition { IS_PRESENT, CONTAINS }

    enum Strategy { ALL, AT_LEAST_ONE }
}
