package eu.simpl.onboarding.service;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.CompositeStrategy;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.EidasCondition;
import eu.simpl.onboarding.domain.EidasPersonType;
import eu.simpl.onboarding.domain.RuleType;
import eu.simpl.onboarding.eidas.EidasCatalogue;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.store.Db;
import eu.simpl.onboarding.store.RuleStore;
import eu.simpl.onboarding.store.RuleStore.RuleRow;
import eu.simpl.onboarding.store.TemplateStore;
import eu.simpl.onboarding.store.TemplateStore.DocTemplateRow;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.JsonBody;
import eu.simpl.onboarding.web.ProblemType;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Validation rules of a template (SIMPL-10510, SIMPL-20251, D8, D22, D24, D52). */
@Service
public class RuleService {

    public static final Pattern NON_BLANK = Pattern.compile("\\S");
    public static final Pattern HTTPS_URI = Pattern.compile("^https://[^/?#@\\s]+([/?#]\\S*)?$");
    private static final int MAX_DEPTH = 3;
    private static final String[] RULE_PROPERTIES = {
        "id",
        "ruleType",
        "name",
        "description",
        "validSince",
        "validTo",
        "active",
        "documentTemplate",
        "forApproval",
        "required",
        "used",
        "validationUri",
        "rules",
        "strategy",
        "eidasPersonType",
        "eidasAttribute",
        "eidasAttributeCondition",
        "eidasAttributeValue",
        "creationTimestamp",
        "updateTimestamp"
    };

    private final RuleStore rules;
    private final TemplateStore templates;
    private final BusinessLog log;
    private final boolean eidasEnabled;
    private final Set<String> allowedHosts;

    public RuleService(RuleStore rules, TemplateStore templates, BusinessLog log, OnboardingProperties props) {
        this.rules = rules;
        this.templates = templates;
        this.log = log;
        this.eidasEnabled = props.eidasEnabled();
        Set<String> hosts = new HashSet<>();
        if (props.validationAllowedHosts() != null) {
            props.validationAllowedHosts().stream()
                    .map(h -> h.trim().toLowerCase(Locale.ROOT))
                    .filter(h -> !h.isEmpty())
                    .forEach(hosts::add);
        }
        this.allowedHosts = hosts;
    }

    /** A parsed rule of a request body; children only for COMPOSITE. */
    record RuleInput(
            UUID id,
            RuleType type,
            String name,
            String description,
            Instant validSince,
            Instant validTo,
            boolean active,
            boolean forApproval,
            boolean required,
            UUID documentTemplateId,
            String validationUri,
            CompositeStrategy strategy,
            EidasPersonType personType,
            UUID eidasAttributeId,
            EidasCondition condition,
            String eidasValue,
            List<RuleInput> children) {

        boolean usesEidas() {
            return type == RuleType.EIDAS || children.stream().anyMatch(RuleInput::usesEidas);
        }
    }

    // Reads

    public Obj list(UUID templateId, String orderBy) {
        requireTemplate(templateId);
        Tree tree = tree(templateId);
        List<RuleRow> top = new ArrayList<>(tree.children(null));
        top.sort(comparator(orderBy));
        return new Obj().with("content", top.stream().map(tree::view).toList());
    }

    private static java.util.Comparator<RuleRow> comparator(String orderBy) {
        String first = orderBy.split(",")[0].trim();
        boolean desc = first.endsWith("DESC");
        java.util.Comparator<RuleRow> c = switch (first.split(" ")[0]) {
            case "name" -> java.util.Comparator.comparing(RuleRow::name);
            case "created_at" -> java.util.Comparator.comparing(RuleRow::createdAt);
            case "updated_at" -> java.util.Comparator.comparing(RuleRow::updatedAt);
            case "rule_type" -> java.util.Comparator.comparing(r -> r.type().name());
            default -> java.util.Comparator.comparing(r -> r.id().toString());
        };
        return desc ? c.reversed() : c;
    }

    public static final Map<String, String> SORT = Map.of(
            "id",
            "id",
            "name",
            "name",
            "creationTimestamp",
            "created_at",
            "updateTimestamp",
            "updated_at",
            "ruleType",
            "rule_type");

    public Obj get(UUID templateId, UUID ruleId) {
        requireTemplate(templateId);
        RuleRow rule = rules.topLevel(templateId, ruleId)
                .orElseThrow(() -> ApiException.notFound("Validation rule not found"));
        return tree(templateId).view(rule);
    }

    private void requireTemplate(UUID templateId) {
        templates.find(templateId).orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
    }

    private void lockTemplate(UUID templateId) {
        templates
                .findForUpdate(templateId)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
    }

    // Writes

    @Transactional
    public Obj create(Caller caller, UUID templateId, byte[] body) {
        RuleInput input = parse(JsonBody.object(body), 1, true);
        lockTemplate(templateId);
        checkReferences(templateId, input);
        checkFeature(input);
        Instant now = Db.now();
        UUID id = UUID.randomUUID();
        insertTree(templateId, null, rules.nextPosition(templateId), input, id, now, now);
        log.adminChange(
                "validation_rule_changed", BusinessLog.Actor.user(caller.username()), "validationRule", id, "created");
        return tree(templateId).view(rules.topLevel(templateId, id).orElseThrow());
    }

    @Transactional
    public Obj update(Caller caller, UUID templateId, UUID ruleId, byte[] body) {
        RuleInput input = parse(JsonBody.object(body), 1, true);
        if (input.id() != null && !input.id().equals(ruleId)) {
            throw ApiException.invalid("Property id must match the path parameter validationRuleId");
        }
        lockTemplate(templateId);
        RuleRow current = rules.topLevel(templateId, ruleId)
                .orElseThrow(() -> ApiException.notFound("Validation rule not found"));
        if (current.type() != input.type()) {
            throw ApiException.invalid("The rule type cannot be modified");
        }
        checkReferences(templateId, input);
        checkFeature(input);
        replace(templateId, current, input);
        log.adminChange(
                "validation_rule_changed",
                BusinessLog.Actor.user(caller.username()),
                "validationRule",
                ruleId,
                "updated");
        return tree(templateId).view(rules.topLevel(templateId, ruleId).orElseThrow());
    }

    private void replace(UUID templateId, RuleRow current, RuleInput input) {
        rules.delete(current.id());
        insertTree(templateId, null, current.position(), input, current.id(), current.createdAt(), Db.now());
    }

    @Transactional
    public void delete(Caller caller, UUID templateId, UUID ruleId) {
        lockTemplate(templateId);
        rules.topLevel(templateId, ruleId).orElseThrow(() -> ApiException.notFound("Validation rule not found"));
        if (rules.used(ruleId)) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE, "The validation rule has been run on a request");
        }
        rules.delete(ruleId);
        log.adminChange(
                "validation_rule_changed",
                BusinessLog.Actor.user(caller.username()),
                "validationRule",
                ruleId,
                "deleted");
    }

    /** D52: the body replaces the whole list in one transaction. */
    @Transactional
    public Obj replaceAll(Caller caller, UUID templateId, byte[] body) {
        JsonBody json = JsonBody.object(body).only("content");
        List<RuleInput> inputs = new ArrayList<>();
        for (JsonBody item : json.requiredArray("content", 100)) {
            inputs.add(parse(item, 1, true));
        }
        lockTemplate(templateId);
        Map<UUID, RuleRow> existing = new HashMap<>();
        tree(templateId).children(null).forEach(r -> existing.put(r.id(), r));
        Set<UUID> kept = new HashSet<>();
        for (RuleInput input : inputs) {
            if (input.id() != null) {
                RuleRow current = existing.get(input.id());
                if (current == null) {
                    throw ApiException.invalid("Validation rule " + input.id() + " is not part of this template");
                }
                if (!kept.add(input.id())) {
                    throw ApiException.invalid("Validation rule " + input.id() + " appears twice");
                }
                if (current.type() != input.type()) {
                    throw ApiException.invalid("The rule type cannot be modified");
                }
            }
            checkReferences(templateId, input);
        }
        for (UUID id : existing.keySet()) {
            if (!kept.contains(id) && rules.used(id)) {
                throw new ApiException(
                        ProblemType.RESOURCE_IN_USE,
                        "A validation rule that has been run on a request cannot be deleted");
            }
        }
        inputs.forEach(this::checkFeature);
        existing.keySet().stream().filter(id -> !kept.contains(id)).forEach(rules::delete);
        Instant now = Db.now();
        int position = 0;
        for (RuleInput input : inputs) {
            if (input.id() != null) {
                RuleRow current = existing.get(input.id());
                rules.delete(current.id());
                insertTree(templateId, null, position++, input, current.id(), current.createdAt(), now);
            } else {
                insertTree(templateId, null, position++, input, UUID.randomUUID(), now, now);
            }
        }
        log.adminChange(
                "validation_rule_changed",
                BusinessLog.Actor.user(caller.username()),
                "validationRule",
                templateId,
                "replaced");
        Tree tree = tree(templateId);
        return new Obj()
                .with("content", tree.children(null).stream().map(tree::view).toList());
    }

    private void insertTree(
            UUID templateId, UUID parentId, int position, RuleInput in, UUID id, Instant created, Instant now) {
        rules.insert(new RuleRow(
                id,
                templateId,
                parentId,
                position,
                in.type(),
                in.name(),
                in.description(),
                in.validSince(),
                in.validTo(),
                in.active(),
                in.forApproval(),
                in.required(),
                in.documentTemplateId(),
                in.validationUri(),
                in.strategy(),
                in.personType(),
                in.eidasAttributeId(),
                in.condition(),
                in.eidasValue(),
                created,
                now));
        int childPosition = 0;
        for (RuleInput child : in.children()) {
            insertTree(templateId, id, childPosition++, child, UUID.randomUUID(), now, now);
        }
    }

    private void checkFeature(RuleInput input) {
        if (!eidasEnabled && input.usesEidas()) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, TemplateService.FEATURE_DISABLED);
        }
    }

    /** Document templates must belong to the template; an EIDAS rule needs the EIDAS document template. */
    private void checkReferences(UUID templateId, RuleInput input) {
        if (input.documentTemplateId() != null) {
            DocTemplateRow doc = templates
                    .document(input.documentTemplateId())
                    .filter(d -> d.templateId().equals(templateId))
                    .orElseThrow(
                            () -> ApiException.invalid(
                                    "Property documentTemplate.id names no document template of this onboarding procedure template"));
            if (input.type() == RuleType.EIDAS && doc.type() != DocumentType.EIDAS) {
                throw ApiException.invalid("An eIDAS rule must use the document template of type eIDAS");
            }
        }
        input.children().forEach(c -> checkReferences(templateId, c));
    }

    // Parsing

    RuleInput parse(JsonBody json, int depth, boolean topLevel) {
        json.only(RULE_PROPERTIES);
        UUID id = json.uuid("id").orElse(null);
        RuleType type = json.requiredEnum("ruleType", RuleType.class);
        String name = json.pattern("name", 1, 255, NON_BLANK).orElseThrow(() -> json.missing("name"));
        String description = json.requiredString("description", 0, 500);
        Instant validSince = json.dateTime("validSince")
                .orElseThrow(() -> json.missing("validSince"))
                .toInstant();
        Instant validTo = json.dateTime("validTo").map(t -> t.toInstant()).orElse(null);
        if (validTo != null && !validTo.isAfter(validSince)) {
            throw ApiException.invalid("Property " + json.name("validTo") + " must be after validSince");
        }
        boolean active =
                topLevel ? json.requiredBool("active") : json.bool("active").orElse(true);
        boolean forApproval = topLevel
                ? json.requiredBool("forApproval")
                : json.bool("forApproval").orElse(false);
        boolean required =
                topLevel ? json.requiredBool("required") : json.bool("required").orElse(false);
        json.bool("used");
        json.dateTime("creationTimestamp");
        json.dateTime("updateTimestamp");
        Optional<JsonBody> documentTemplate = json.object("documentTemplate");
        documentTemplate.ifPresent(d -> d.only(
                "id", "name", "description", "mandatory", "mimeType", "type", "creationTimestamp", "updateTimestamp"));
        UUID documentTemplateId = documentTemplate.flatMap(d -> d.uuid("id")).orElse(null);
        String uri = json.pattern("validationUri", 1, 2048, HTTPS_URI).orElse(null);
        CompositeStrategy strategy =
                json.enumValue("strategy", CompositeStrategy.class).orElse(null);
        EidasPersonType personType =
                json.enumValue("eidasPersonType", EidasPersonType.class).orElse(null);
        UUID attributeId = json.object("eidasAttribute")
                .map(a -> {
                    a.only("id", "uri", "friendlyName", "humanReadableName", "category", "personType");
                    return a.requiredUuid("id");
                })
                .orElse(null);
        EidasCondition condition =
                json.enumValue("eidasAttributeCondition", EidasCondition.class).orElse(null);
        String value = json.string("eidasAttributeValue", 0, 1000).orElse(null);
        List<RuleInput> children = new ArrayList<>();
        switch (type) {
            case DOCUMENT_PRESENCE_CHECK -> requireDocument(json, documentTemplateId);
            case DOCUMENT_CONTENT_CHECK -> {
                requireDocument(json, documentTemplateId);
                checkValidationUri(json, uri);
            }
            case EIDAS -> {
                requireDocument(json, documentTemplateId);
                checkEidas(json, personType, attributeId, condition, value);
            }
            case COMPOSITE -> {
                if (depth >= MAX_DEPTH + 1) {
                    throw ApiException.invalid("Composite rules can be nested at most " + MAX_DEPTH + " levels deep");
                }
                List<JsonBody> items = json.requiredArray("rules", 10);
                if (items.size() < 2) {
                    throw ApiException.invalid("A composite rule needs between 2 and 10 rules");
                }
                for (JsonBody item : items) {
                    children.add(parse(item, depth + 1, false));
                }
                if (strategy == null) {
                    strategy = CompositeStrategy.ALL;
                }
                documentTemplateId = null;
            }
        }
        if (type == RuleType.COMPOSITE && depth > MAX_DEPTH) {
            throw ApiException.invalid("Composite rules can be nested at most " + MAX_DEPTH + " levels deep");
        }
        return new RuleInput(
                id,
                type,
                name,
                description,
                validSince,
                validTo,
                active,
                forApproval,
                required,
                documentTemplateId,
                type == RuleType.DOCUMENT_CONTENT_CHECK ? uri : null,
                type == RuleType.COMPOSITE ? strategy : null,
                type == RuleType.EIDAS ? personType : null,
                type == RuleType.EIDAS ? attributeId : null,
                type == RuleType.EIDAS ? condition : null,
                type == RuleType.EIDAS && condition == EidasCondition.CONTAINS ? value : null,
                children);
    }

    private static void requireDocument(JsonBody json, UUID documentTemplateId) {
        if (documentTemplateId == null) {
            throw json.missing("documentTemplate.id");
        }
    }

    private void checkValidationUri(JsonBody json, String uri) {
        if (uri == null) {
            throw json.missing("validationUri");
        }
        try {
            URI parsed = new URI(uri);
            String host = parsed.getHost();
            if (!"https".equalsIgnoreCase(parsed.getScheme()) || host == null || parsed.getRawUserInfo() != null) {
                throw ApiException.invalid("Property " + json.name("validationUri") + " must be an https URI");
            }
            if (!allowedHosts.contains(host.toLowerCase(Locale.ROOT))) {
                throw ApiException.invalid("The host of " + json.name("validationUri") + " is not on the allow list");
            }
        } catch (URISyntaxException e) {
            throw ApiException.invalid("Property " + json.name("validationUri") + " is not a valid URI");
        }
    }

    private static void checkEidas(
            JsonBody json, EidasPersonType personType, UUID attributeId, EidasCondition condition, String value) {
        if (personType == null) {
            throw json.missing("eidasPersonType");
        }
        if (attributeId == null) {
            throw json.missing("eidasAttribute.id");
        }
        if (EidasCatalogue.byId(attributeId).isEmpty()) {
            throw ApiException.invalid(
                    "Property " + json.name("eidasAttribute.id") + " names an unknown eIDAS attribute");
        }
        if (condition == null) {
            throw json.missing("eidasAttributeCondition");
        }
        if (condition == EidasCondition.CONTAINS && (value == null || value.isEmpty())) {
            throw ApiException.invalid("Property " + json.name("eidasAttributeValue") + " is required for CONTAINS");
        }
    }

    // Views

    Tree tree(UUID templateId) {
        Map<UUID, DocTemplateRow> docs = new HashMap<>();
        templates.documents(templateId).forEach(d -> docs.put(d.id(), d));
        return new Tree(rules.ofTemplate(templateId), docs);
    }

    /** The rules of one template, with views that nest children. */
    final class Tree {
        private final Map<UUID, List<RuleRow>> byParent = new HashMap<>();
        private final Map<UUID, DocTemplateRow> documents;

        Tree(List<RuleRow> all, Map<UUID, DocTemplateRow> documents) {
            this.documents = documents;
            all.forEach(r -> byParent.computeIfAbsent(r.parentId(), k -> new ArrayList<>())
                    .add(r));
        }

        List<RuleRow> children(UUID parentId) {
            return byParent.getOrDefault(parentId, List.of());
        }

        Obj view(RuleRow r) {
            Obj view = new Obj()
                    .with("id", r.id().toString())
                    .with("ruleType", r.type())
                    .with("name", r.name())
                    .with("description", r.description() == null ? "" : r.description())
                    .with("validSince", r.validSince())
                    .with("validTo", r.validTo())
                    .with("active", r.active());
            DocTemplateRow doc = r.documentTemplateId() == null ? null : documents.get(r.documentTemplateId());
            if (doc != null) {
                view.with("documentTemplate", Views.documentTemplate(doc));
            }
            view.with("forApproval", r.forApproval()).with("required", r.required());
            if (r.parentId() == null) {
                view.with("used", rules.used(r.id()));
            }
            view.with("validationUri", r.validationUri());
            if (r.type() == RuleType.COMPOSITE) {
                view.with("rules", children(r.id()).stream().map(this::view).toList());
            }
            view.with("strategy", r.strategy()).with("eidasPersonType", r.personType());
            if (r.eidasAttributeId() != null) {
                EidasCatalogue.byId(r.eidasAttributeId())
                        .ifPresent(a -> view.with("eidasAttribute", Views.eidasAttribute(a)));
            }
            return view.with("eidasAttributeCondition", r.condition())
                    .with("eidasAttributeValue", r.eidasValue())
                    .with("creationTimestamp", r.createdAt())
                    .with("updateTimestamp", r.updatedAt());
        }
    }
}
