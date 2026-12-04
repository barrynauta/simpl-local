package eu.simpl.onboarding.template;

import eu.simpl.onboarding.api.Bodies.RuleBody;
import eu.simpl.onboarding.api.Dtos.RuleDto;
import eu.simpl.onboarding.api.Dtos.RuleListDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.common.ProblemType;
import eu.simpl.onboarding.domain.RuleDefinition;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.persistence.RuleExecutionRepository;
import eu.simpl.onboarding.persistence.TemplateEntity;
import eu.simpl.onboarding.persistence.ValidationRuleEntity;
import eu.simpl.onboarding.persistence.ValidationRuleRepository;
import eu.simpl.onboarding.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Validation rules of a template (decisions D8, D22, D24). A rule is stored as its {@link RuleDefinition}; requests keep
 * a snapshot, so changing or deleting a rule never touches an existing request (SIMPL-24263).
 */
@Service
public class RuleService {

    private static final int MAX_BULK = 100;

    /** Sort properties of GET .../validationRules. */
    static final Map<String, Comparator<RuleDefinition>> SORTABLE = Map.of(
            "id", Comparator.comparing(r -> r.id().toString()),
            "name", Comparator.comparing(RuleDefinition::name, String.CASE_INSENSITIVE_ORDER),
            "ruleType", Comparator.comparing(r -> r.ruleType().name()),
            "validSince", Comparator.comparing(RuleDefinition::validSince),
            "validTo", Comparator.comparing(RuleDefinition::validTo, Comparator.nullsLast(Comparator.naturalOrder())),
            "creationTimestamp", Comparator.comparing(RuleDefinition::creationTimestamp),
            "updateTimestamp", Comparator.comparing(RuleDefinition::updateTimestamp));

    private final ValidationRuleRepository rules;
    private final RuleExecutionRepository executions;
    private final TemplateService templates;
    private final RuleValidator validator;
    private final TemplateMapper mapper;
    private final BusinessLog businessLog;
    private final JsonMapper json;
    private final TransactionTemplate tx;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public RuleService(
            ValidationRuleRepository rules,
            RuleExecutionRepository executions,
            TemplateService templates,
            RuleValidator validator,
            TemplateMapper mapper,
            BusinessLog businessLog,
            JsonMapper json,
            TransactionTemplate tx,
            Clock clock) {
        this.rules = rules;
        this.executions = executions;
        this.templates = templates;
        this.validator = validator;
        this.mapper = mapper;
        this.businessLog = businessLog;
        this.json = json;
        this.tx = tx;
        this.clock = clock;
    }

    public RuleListDto list(UUID templateId, List<String> sort) {
        Comparator<RuleDefinition> order = comparator(sort);
        return tx.execute(status -> {
            TemplateEntity template = templates.load(templateId);
            Map<UUID, DocumentTemplateEntity> slots = slots(template);
            List<RuleDto> content = rules.findByTemplateId(templateId).stream()
                    .map(this::definition)
                    .sorted(order)
                    .map(d -> mapper.rule(sortChildren(d, order), slots, executions.existsBySourceRuleId(d.id())))
                    .toList();
            return new RuleListDto(content);
        });
    }

    static Comparator<RuleDefinition> comparator(List<String> sort) {
        Comparator<RuleDefinition> result = null;
        List<String> criteria = sort == null || sort.isEmpty() ? List.of("id,ASC") : sort;
        for (String criterion : criteria) {
            Comparator<RuleDefinition> one = criterion(criterion);
            result = result == null ? one : result.thenComparing(one);
        }
        return result.thenComparing(SORTABLE.get("id"));
    }

    private static Comparator<RuleDefinition> criterion(String criterion) {
        String[] parts = criterion.split(",");
        Comparator<RuleDefinition> one = parts.length == 1 || parts.length == 2 ? SORTABLE.get(parts[0].trim()) : null;
        if (one == null) {
            throw ApiException.invalid("'sort' must be property,(asc|desc) with a supported property");
        }
        if (parts.length < 2) {
            return one;
        }
        String direction = parts[1].trim();
        if ("desc".equalsIgnoreCase(direction)) {
            return one.reversed();
        }
        if (!"asc".equalsIgnoreCase(direction)) {
            throw ApiException.invalid("'sort' direction must be asc or desc");
        }
        return one;
    }

    private static RuleDefinition sortChildren(RuleDefinition d, Comparator<RuleDefinition> order) {
        if (d.rules() == null) {
            return d;
        }
        List<RuleDefinition> children = d.rules().stream()
                .map(c -> sortChildren(c, order))
                .sorted(order)
                .toList();
        return new RuleDefinition(
                d.id(),
                d.ruleType(),
                d.name(),
                d.description(),
                d.validSince(),
                d.validTo(),
                d.active(),
                d.forApproval(),
                d.required(),
                d.documentTemplateId(),
                d.validationUri(),
                d.strategy(),
                children,
                d.eidasPersonType(),
                d.eidasAttributeId(),
                d.eidasAttributeCondition(),
                d.eidasAttributeValue(),
                d.creationTimestamp(),
                d.updateTimestamp());
    }

    public RuleDto get(UUID templateId, UUID ruleId) {
        return tx.execute(status -> {
            TemplateEntity template = templates.load(templateId);
            ValidationRuleEntity rule = load(templateId, ruleId);
            return toDto(rule, slots(template));
        });
    }

    public RuleDto create(UUID templateId, RuleBody body, CurrentUser user) {
        validator.checkShape(body, true);
        return tx.execute(status -> {
            TemplateEntity template = templates.load(templateId);
            Map<UUID, DocumentTemplateEntity> slots = slots(template);
            ValidationRuleEntity rule = insert(templateId, body, slots, clock.instant());
            log(rule, user, "created");
            return toDto(rule, slots);
        });
    }

    public RuleDto update(UUID templateId, UUID ruleId, RuleBody body, CurrentUser user) {
        validator.checkShape(body, true);
        return tx.execute(status -> {
            TemplateEntity template = templates.load(templateId);
            ValidationRuleEntity rule = load(templateId, ruleId);
            Map<UUID, DocumentTemplateEntity> slots = slots(template);
            change(rule, body, slots, clock.instant());
            log(rule, user, "updated");
            return toDto(rule, slots);
        });
    }

    /**
     * Bulk update (published updateValidationRules): rules with an id are updated, rules without are created. Stored
     * rules not in the list are kept; the OpenAPI describes no deletion here.
     *
     * @param templateId the template
     * @param body the full list
     * @param user the T2IAA_M
     * @return the stored list
     */
    public RuleListDto replaceAll(UUID templateId, List<RuleBody> body, CurrentUser user) {
        if (body.size() > MAX_BULK) {
            throw ApiException.invalid("At most 100 rules are allowed");
        }
        Set<UUID> ids = new HashSet<>();
        for (RuleBody rule : body) {
            validator.checkShape(rule, true);
            if (rule.id() != null && !ids.add(rule.id())) {
                throw ApiException.invalid("A rule id appears twice");
            }
        }
        return tx.execute(status -> {
            TemplateEntity template = templates.load(templateId);
            Map<UUID, DocumentTemplateEntity> slots = slots(template);
            Map<UUID, ValidationRuleEntity> stored = rules.findByTemplateId(templateId).stream()
                    .collect(Collectors.toMap(ValidationRuleEntity::getId, Function.identity()));
            Instant now = clock.instant();
            List<ValidationRuleEntity> result = new ArrayList<>();
            for (RuleBody rule : body) {
                if (rule.id() == null) {
                    result.add(insert(templateId, rule, slots, now));
                } else {
                    ValidationRuleEntity existing = stored.remove(rule.id());
                    if (existing == null) {
                        throw ApiException.invalid("'id' " + rule.id() + " is not a rule of this template");
                    }
                    change(existing, rule, slots, now);
                    result.add(existing);
                }
            }
            rules.flush();
            businessLog
                    .entry(BusinessLog.RULE_CHANGED, BusinessLog.Actor.user(user.username()))
                    .with("templateId", templateId)
                    .with("change", "bulk_updated")
                    .with("ruleCount", result.size())
                    .log();
            return new RuleListDto(result.stream().map(r -> toDto(r, slots)).toList());
        });
    }

    public void delete(UUID templateId, UUID ruleId, CurrentUser user) {
        tx.executeWithoutResult(status -> {
            templates.load(templateId);
            ValidationRuleEntity rule = load(templateId, ruleId);
            if (executions.existsBySourceRuleId(rule.getId())) {
                throw new ApiException(
                        ProblemType.RESOURCE_IN_USE, "The validation rule is used by an onboarding request");
            }
            rules.delete(rule);
            log(rule, user, "deleted");
        });
    }

    private ValidationRuleEntity insert(
            UUID templateId, RuleBody body, Map<UUID, DocumentTemplateEntity> slots, Instant now) {
        UUID id = UUID.randomUUID();
        RuleDefinition definition = validator.toDefinition(body, slots, id, now, now);
        ValidationRuleEntity rule = new ValidationRuleEntity(id, templateId, body.ruleType(), now);
        store(rule, definition, now);
        return rules.saveAndFlush(rule);
    }

    private void change(
            ValidationRuleEntity rule, RuleBody body, Map<UUID, DocumentTemplateEntity> slots, Instant now) {
        if (body.ruleType() != rule.getRuleType()) {
            throw ApiException.invalid(Messages.RULE_TYPE_IMMUTABLE);
        }
        RuleDefinition definition = validator.toDefinition(body, slots, rule.getId(), rule.getCreatedAt(), now);
        store(rule, definition, now);
    }

    private void store(ValidationRuleEntity rule, RuleDefinition d, Instant now) {
        rule.update(
                d.name(),
                d.description(),
                d.validSince(),
                d.validTo(),
                d.active(),
                d.forApproval(),
                d.required(),
                json.writeValueAsString(d),
                now);
    }

    private ValidationRuleEntity load(UUID templateId, UUID ruleId) {
        return rules.findByIdAndTemplateId(ruleId, templateId)
                .orElseThrow(() -> ApiException.notFound("The validation rule does not exist"));
    }

    private RuleDefinition definition(ValidationRuleEntity rule) {
        return json.readValue(rule.getDefinition(), RuleDefinition.class);
    }

    private RuleDto toDto(ValidationRuleEntity rule, Map<UUID, DocumentTemplateEntity> slots) {
        return mapper.rule(definition(rule), slots, executions.existsBySourceRuleId(rule.getId()));
    }

    private static Map<UUID, DocumentTemplateEntity> slots(TemplateEntity template) {
        Map<UUID, DocumentTemplateEntity> slots = new HashMap<>();
        template.getDocumentTemplates().forEach(d -> slots.put(d.getId(), d));
        return slots;
    }

    private void log(ValidationRuleEntity rule, CurrentUser user, String change) {
        businessLog
                .entry(BusinessLog.RULE_CHANGED, BusinessLog.Actor.user(user.username()))
                .with("templateId", rule.getTemplateId())
                .with("validationRuleId", rule.getId())
                .with("change", change)
                .log();
    }
}
