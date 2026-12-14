package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.CompositeStrategy;
import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import eu.europa.ec.simpl.onboarding.domain.EidasCondition;
import eu.europa.ec.simpl.onboarding.domain.EidasPersonType;
import eu.europa.ec.simpl.onboarding.domain.RuleType;
import eu.europa.ec.simpl.onboarding.eidas.EidasCatalogue;
import eu.europa.ec.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingTemplateEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingTemplateRepository;
import eu.europa.ec.simpl.onboarding.persistence.ValidationRuleEntity;
import eu.europa.ec.simpl.onboarding.persistence.ValidationRuleRepository;
import eu.europa.ec.simpl.onboarding.web.ApiException;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Validation rules of a template (SIMPL-7923/7928/8499/8500/24263, D8 as settled, D24, D52 as settled: the bulk PUT
 * replaces the list and rules used by requests may be deleted; snapshots stay).
 */
@Service
public class RuleService {

    public static final Map<String, String> SORT_FIELDS = Map.of(
            "name", "name",
            "ruleType", "ruleType",
            "creationTimestamp", "creationTimestamp",
            "updateTimestamp", "updateTimestamp",
            "validSince", "validSince",
            "validTo", "validTo",
            "active", "active",
            "id", "id");

    private final ValidationRuleRepository rules;
    private final OnboardingTemplateRepository templates;
    private final EidasCatalogue catalogue;
    private final OnboardingProperties properties;
    private final Clock clock;

    public RuleService(
            ValidationRuleRepository rules,
            OnboardingTemplateRepository templates,
            EidasCatalogue catalogue,
            OnboardingProperties properties,
            Clock clock) {
        this.rules = rules;
        this.templates = templates;
        this.catalogue = catalogue;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ValidationRuleEntity> list(UUID templateId, List<String> sort) {
        template(templateId);
        List<ValidationRuleEntity> list = rules.findByTemplateIdAndParentIsNull(
                templateId, Paging.sort(sort, SORT_FIELDS, Sort.by("position", "creationTimestamp")));
        list.forEach(RuleService::initialise);
        return list;
    }

    @Transactional(readOnly = true)
    public ValidationRuleEntity get(UUID templateId, UUID ruleId) {
        template(templateId);
        ValidationRuleEntity r = topLevel(templateId, ruleId);
        initialise(r);
        return r;
    }

    @Transactional
    public ValidationRuleEntity create(UUID templateId, Dtos.RuleInput body) {
        OnboardingTemplateEntity t = template(templateId);
        if (body == null) {
            throw ApiException.badRequest("The request body is required");
        }
        Instant now = clock.instant();
        ValidationRuleEntity r = new ValidationRuleEntity(UUID.randomUUID(), templateId, ruleType(body), now);
        apply(r, body, t, true, 1, now);
        r.setPosition(nextPosition(templateId));
        ValidationRuleEntity saved = rules.save(r);
        initialise(saved);
        return saved;
    }

    @Transactional
    public ValidationRuleEntity update(UUID templateId, UUID ruleId, Dtos.RuleInput body) {
        OnboardingTemplateEntity t = template(templateId);
        ValidationRuleEntity r = topLevel(templateId, ruleId);
        if (body == null) {
            throw ApiException.badRequest("The request body is required");
        }
        Instant now = clock.instant();
        r.setRuleType(ruleType(body));
        apply(r, body, t, true, 1, now);
        r.touch(now);
        rules.flush();
        initialise(r);
        return r;
    }

    @Transactional
    public void delete(UUID templateId, UUID ruleId) {
        template(templateId);
        rules.delete(topLevel(templateId, ruleId));
    }

    @Transactional
    public List<ValidationRuleEntity> replaceAll(UUID templateId, Dtos.RuleListInput body) {
        OnboardingTemplateEntity t = template(templateId);
        List<Dtos.RuleInput> content = body == null || body.content() == null ? List.of() : body.content();
        Map<UUID, ValidationRuleEntity> existing = new HashMap<>();
        for (ValidationRuleEntity r : rules.findByTemplateIdAndParentIsNull(templateId, Sort.unsorted())) {
            existing.put(r.getId(), r);
        }
        Instant now = clock.instant();
        Set<UUID> kept = new HashSet<>();
        List<ValidationRuleEntity> result = new ArrayList<>();
        int position = 0;
        for (Dtos.RuleInput in : content) {
            if (in == null) {
                throw ApiException.badRequest("A validation rule is empty");
            }
            ValidationRuleEntity r = in.id() == null ? null : existing.get(in.id());
            if (r == null) {
                r = new ValidationRuleEntity(UUID.randomUUID(), templateId, ruleType(in), now);
            } else {
                if (!kept.add(r.getId())) {
                    throw ApiException.badRequest("A validation rule appears twice");
                }
                r.setRuleType(ruleType(in));
                r.touch(now);
            }
            apply(r, in, t, true, 1, now);
            r.setPosition(position++);
            result.add(r);
        }
        for (ValidationRuleEntity old : existing.values()) {
            if (!kept.contains(old.getId())) {
                rules.delete(old);
            }
        }
        rules.flush();
        List<ValidationRuleEntity> saved = rules.saveAll(result);
        saved.forEach(RuleService::initialise);
        return saved;
    }

    // ----- helpers -----

    private OnboardingTemplateEntity template(UUID id) {
        return templates
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
    }

    private ValidationRuleEntity topLevel(UUID templateId, UUID ruleId) {
        return rules.findById(ruleId)
                .filter(r -> r.getTemplateId().equals(templateId) && r.getParent() == null)
                .orElseThrow(() -> ApiException.notFound("Validation rule not found"));
    }

    private int nextPosition(UUID templateId) {
        return rules.findByTemplateIdAndParentIsNull(templateId, Sort.unsorted()).stream()
                        .mapToInt(ValidationRuleEntity::getPosition)
                        .max()
                        .orElse(-1)
                + 1;
    }

    private static void initialise(ValidationRuleEntity r) {
        r.getChildren().forEach(RuleService::initialise);
    }

    private static RuleType ruleType(Dtos.RuleInput in) {
        if (in.ruleType() == null) {
            throw ApiException.badRequest("ruleType is required");
        }
        try {
            return RuleType.valueOf(in.ruleType().trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Unknown ruleType");
        }
    }

    private void apply(
            ValidationRuleEntity r,
            Dtos.RuleInput in,
            OnboardingTemplateEntity t,
            boolean topLevel,
            int depth,
            Instant now) {
        RuleType type = r.getRuleType();
        if (in.name() == null || in.name().isBlank()) {
            throw ApiException.badRequest("The rule name is required");
        }
        if (in.name().length() > 255) {
            throw ApiException.badRequest("The rule name must be at most 255 characters");
        }
        if (in.description() != null && in.description().length() > 500) {
            throw ApiException.badRequest("The rule description must be at most 500 characters");
        }
        if (in.validSince() == null) {
            throw ApiException.badRequest("validSince is required");
        }
        if (in.validTo() != null && !in.validTo().isAfter(in.validSince())) {
            throw ApiException.badRequest("validTo must be after validSince");
        }
        if (topLevel && (in.active() == null || in.forApproval() == null || in.required() == null)) {
            throw ApiException.badRequest("active, forApproval and required are required");
        }
        r.setName(in.name());
        r.setDescription(in.description());
        r.setValidSince(in.validSince());
        r.setValidTo(in.validTo());
        r.setActive(in.active() == null || in.active());
        r.setForApproval(in.forApproval() != null && in.forApproval());
        r.setRequired(Boolean.TRUE.equals(in.required()));
        r.setDocumentTemplate(null);
        r.setValidationUri(null);
        r.setStrategy(null);
        r.setEidasPersonType(null);
        r.setEidasAttributeId(null);
        r.setEidasAttributeCondition(null);
        r.setEidasAttributeValue(null);
        switch (type) {
            case DOCUMENT_PRESENCE_CHECK -> r.setDocumentTemplate(documentTemplate(in, t));
            case DOCUMENT_CONTENT_CHECK -> {
                r.setDocumentTemplate(documentTemplate(in, t));
                r.setValidationUri(validationUri(in.validationUri()));
            }
            case EIDAS -> applyEidas(r, in, t);
            case COMPOSITE -> {
                // children below
            }
        }
        List<ValidationRuleEntity> children = r.getChildren();
        if (type == RuleType.COMPOSITE) {
            if (in.strategy() == null) {
                throw ApiException.badRequest("strategy is required for a composite rule");
            }
            try {
                r.setStrategy(CompositeStrategy.valueOf(in.strategy().trim()));
            } catch (IllegalArgumentException e) {
                throw ApiException.badRequest("strategy must be ALL or AT_LEAST_ONE");
            }
            if (in.rules() == null || in.rules().size() < 2) {
                throw ApiException.badRequest("A composite rule needs at least 2 rules");
            }
            if (depth > 20) {
                throw ApiException.badRequest("Composite rules are nested too deeply");
            }
            children.clear();
            int position = 0;
            for (Dtos.RuleInput childIn : in.rules()) {
                if (childIn == null) {
                    throw ApiException.badRequest("A child rule is empty");
                }
                ValidationRuleEntity child =
                        new ValidationRuleEntity(UUID.randomUUID(), r.getTemplateId(), ruleType(childIn), now);
                child.setParent(r);
                apply(child, childIn, t, false, depth + 1, now);
                child.setPosition(position++);
                children.add(child);
            }
        } else {
            children.clear();
        }
    }

    private void applyEidas(ValidationRuleEntity r, Dtos.RuleInput in, OnboardingTemplateEntity t) {
        if (!properties.eidasEnabled()) {
            throw ApiException.forbidden(TemplateService.EIDAS_DISABLED);
        }
        DocumentTemplateEntity doc = documentTemplate(in, t);
        if (doc.getType() != DocumentType.EIDAS) {
            throw ApiException.badRequest("An eIDAS rule needs a document template of type EIDAS");
        }
        r.setDocumentTemplate(doc);
        if (in.eidasPersonType() == null) {
            throw ApiException.badRequest("eidasPersonType is required");
        }
        try {
            r.setEidasPersonType(EidasPersonType.valueOf(in.eidasPersonType().trim()));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("eidasPersonType must be NATURAL_PERSON or LEGAL_PERSON");
        }
        if (in.eidasAttribute() == null || in.eidasAttribute().id() == null) {
            throw ApiException.badRequest("eidasAttribute is required");
        }
        catalogue.byId(in.eidasAttribute().id()).orElseThrow(() -> ApiException.badRequest("Unknown eIDAS attribute"));
        r.setEidasAttributeId(in.eidasAttribute().id());
        if (in.eidasAttributeCondition() == null) {
            throw ApiException.badRequest("eidasAttributeCondition is required");
        }
        EidasCondition condition;
        try {
            condition = EidasCondition.valueOf(in.eidasAttributeCondition().trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("eidasAttributeCondition must be IS_PRESENT or CONTAINS");
        }
        r.setEidasAttributeCondition(condition);
        if (condition == EidasCondition.CONTAINS
                && (in.eidasAttributeValue() == null || in.eidasAttributeValue().isEmpty())) {
            throw ApiException.badRequest("eidasAttributeValue is required for CONTAINS");
        }
        if (in.eidasAttributeValue() != null && in.eidasAttributeValue().length() > 255) {
            throw ApiException.badRequest("eidasAttributeValue must be at most 255 characters");
        }
        r.setEidasAttributeValue(in.eidasAttributeValue());
    }

    private static DocumentTemplateEntity documentTemplate(Dtos.RuleInput in, OnboardingTemplateEntity t) {
        if (in.documentTemplate() == null || in.documentTemplate().id() == null) {
            throw ApiException.badRequest("documentTemplate is required for a rule of type " + in.ruleType());
        }
        return t.getDocumentTemplates().stream()
                .filter(d -> d.getId().equals(in.documentTemplate().id()))
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("Unknown document template for this onboarding template"));
    }

    private static String validationUri(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("validationUri is required for a content check rule");
        }
        if (value.length() > 2048) {
            throw ApiException.badRequest("validationUri is too long");
        }
        try {
            URI uri = new URI(value.trim());
            if (uri.getScheme() == null
                    || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null) {
                throw ApiException.badRequest("validationUri must be an absolute http or https URI");
            }
            return uri.toString();
        } catch (URISyntaxException e) {
            throw ApiException.badRequest("validationUri is not a valid URI");
        }
    }
}
