package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.IdentityAttributeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RuleDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RuleListDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.TemplateDto;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.DocumentTemplateBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.IdentityAttributeBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.RuleBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.RulesBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.TemplateBody;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.DocumentTemplateEntity;
import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import eu.europa.ec.simpl.onboarding.domain.EidasCondition;
import eu.europa.ec.simpl.onboarding.domain.RuleEntity;
import eu.europa.ec.simpl.onboarding.domain.RuleType;
import eu.europa.ec.simpl.onboarding.domain.TemplateEntity;
import eu.europa.ec.simpl.onboarding.error.ApiException;
import eu.europa.ec.simpl.onboarding.error.Messages;
import eu.europa.ec.simpl.onboarding.repo.MimeTypeRepository;
import eu.europa.ec.simpl.onboarding.repo.RequestRepository;
import eu.europa.ec.simpl.onboarding.repo.RuleRepository;
import eu.europa.ec.simpl.onboarding.repo.TemplateRepository;
import eu.europa.ec.simpl.onboarding.util.Check;
import eu.europa.ec.simpl.onboarding.util.Paging;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Onboarding procedure templates, their document templates, identity attributes and rules (D21, D24, D52, D57). */
@Service
public class TemplateService {

    private static final Pattern DOC_NAME = Pattern.compile("^[a-zA-Z0-9 _\\-.@+,=]{1,255}$");
    private static final Map<String, String> RULE_SORT = Map.of(
            "id",
            "id",
            "name",
            "name",
            "ruleType",
            "ruleType",
            "creationTimestamp",
            "createdAt",
            "updateTimestamp",
            "updatedAt",
            "validSince",
            "validSince",
            "validTo",
            "validTo");

    private final TemplateRepository templates;
    private final RuleRepository rules;
    private final RequestRepository requests;
    private final MimeTypeRepository mimeTypes;
    private final ParticipantTypes participantTypes;
    private final EidasCatalogue eidas;
    private final Mapper mapper;
    private final OnboardingProperties props;
    private final Clock clock;

    public TemplateService(
            TemplateRepository templates,
            RuleRepository rules,
            RequestRepository requests,
            MimeTypeRepository mimeTypes,
            ParticipantTypes participantTypes,
            EidasCatalogue eidas,
            Mapper mapper,
            OnboardingProperties props,
            Clock clock) {
        this.templates = templates;
        this.rules = rules;
        this.requests = requests;
        this.mimeTypes = mimeTypes;
        this.participantTypes = participantTypes;
        this.eidas = eidas;
        this.mapper = mapper;
        this.props = props;
        this.clock = clock;
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    // ---------- templates ----------

    @Transactional(readOnly = true)
    public List<TemplateDto> list() {
        return templates.findAllByOrderByCreatedAtAsc().stream()
                .map(mapper::template)
                .toList();
    }

    /** The template, or empty for an unknown id (the operation answers 204, D5 as amended). */
    @Transactional(readOnly = true)
    public Optional<TemplateDto> get(UUID id) {
        return templates.findById(id).map(mapper::template);
    }

    @Transactional
    public TemplateDto create(TemplateBody body) {
        Checked c = check(body, true);
        if (templates.findByParticipantTypeId(c.participantTypeId).isPresent()) {
            throw ApiException.conflict("An onboarding procedure template already exists for this participant type");
        }
        checkEidasDocuments(c.documents);
        Instant now = now();
        TemplateEntity t = new TemplateEntity();
        t.id = UUID.randomUUID();
        t.createdAt = now;
        apply(t, c, body, now);
        int pos = 0;
        for (DocumentTemplateBody d : c.documents) {
            t.documents.add(newDocument(d, d.type() == null ? DocumentType.UPLOAD : d.type(), pos++, now));
        }
        templates.save(t);
        return mapper.template(t);
    }

    @Transactional
    public TemplateDto update(UUID id, TemplateBody body) {
        Checked c = check(body, false);
        TemplateEntity t =
                templates.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding procedure template"));
        if (!c.participantTypeId.equals(t.participantTypeId)
                && templates.existsByParticipantTypeIdAndIdNot(c.participantTypeId, id)) {
            throw ApiException.conflict("An onboarding procedure template already exists for this participant type");
        }
        Map<UUID, DocumentTemplateEntity> existing = new HashMap<>();
        t.documents.forEach(d -> existing.put(d.id, d));
        // Resolve types first: kept, immutable, or required for new ones (D21, REG-004).
        List<DocumentType> types = new ArrayList<>();
        for (DocumentTemplateBody d : c.documents) {
            DocumentTemplateEntity old = d.id() == null ? null : existing.get(d.id());
            if (old != null) {
                if (d.type() != null && d.type() != old.type) {
                    throw ApiException.badRequest(Messages.DOCUMENT_TYPE_IMMUTABLE);
                }
                types.add(old.type);
            } else {
                if (d.type() == null) {
                    throw ApiException.badRequest("documentTemplates.type is required for a new document template");
                }
                types.add(d.type());
            }
        }
        List<DocumentTemplateBody> typed = new ArrayList<>();
        for (int i = 0; i < c.documents.size(); i++) {
            DocumentTemplateBody d = c.documents.get(i);
            typed.add(new DocumentTemplateBody(
                    d.id(), d.name(), d.description(), d.mandatory(), d.mimeType(), types.get(i)));
        }
        Set<UUID> kept = new HashSet<>();
        typed.forEach(d -> {
            if (d.id() != null && existing.containsKey(d.id())) {
                kept.add(d.id());
            }
        });
        Set<UUID> removed = new HashSet<>(existing.keySet());
        removed.removeAll(kept);
        if (!removed.isEmpty() && rules.anyUsesDocumentTemplates(removed)) {
            throw ApiException.unprocessable(Messages.DOCUMENT_TEMPLATE_IN_USE);
        }
        checkEidasDocuments(typed);
        Instant now = now();
        apply(t, c, body, now);
        List<DocumentTemplateEntity> next = new ArrayList<>();
        int pos = 0;
        for (DocumentTemplateBody d : typed) {
            DocumentTemplateEntity old = d.id() == null ? null : existing.get(d.id());
            if (old != null) {
                old.position = pos++;
                old.name = d.name();
                old.description = d.description();
                old.mandatory = d.mandatory();
                old.mimeTypeId = d.mimeType().id();
                old.updatedAt = now;
                next.add(old);
            } else {
                next.add(newDocument(d, d.type(), pos++, now));
            }
        }
        t.documents.clear();
        t.documents.addAll(next);
        t.updatedAt = now;
        templates.saveAndFlush(t);
        return mapper.template(t);
    }

    @Transactional
    public void delete(UUID id) {
        TemplateEntity t =
                templates.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding procedure template"));
        if (requests.existsByTemplateId(id)) {
            throw ApiException.conflict("The onboarding procedure template is used by onboarding requests");
        }
        rules.deleteAllOfTemplate(id);
        templates.delete(t);
    }

    @Transactional(readOnly = true)
    public List<IdentityAttributeDto> identityAttributes(UUID id) {
        TemplateEntity t =
                templates.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding procedure template"));
        return t.identityAttributes.stream().map(IdentityAttributeDto::new).toList();
    }

    @Transactional
    public void setIdentityAttributes(UUID id, List<IdentityAttributeBody> body) {
        List<String> codes = codes(Check.present(body, "body"));
        TemplateEntity t =
                templates.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding procedure template"));
        t.identityAttributes.clear();
        t.identityAttributes.addAll(codes);
        t.updatedAt = now();
    }

    static List<String> codes(List<IdentityAttributeBody> body) {
        Set<String> out = new LinkedHashSet<>();
        for (IdentityAttributeBody a : body) {
            if (a == null) {
                throw ApiException.badRequest("identityAttributes.code is required");
            }
            out.add(Check.text(a.code(), "identityAttributes.code", 255).trim());
        }
        return new ArrayList<>(out);
    }

    private record Checked(UUID participantTypeId, List<DocumentTemplateBody> documents, List<String> codes) {}

    private Checked check(TemplateBody body, boolean create) {
        Check.present(body, "body");
        if (body.participantType() == null || body.participantType().id() == null) {
            throw ApiException.badRequest("participantType.id is required");
        }
        Check.text(body.description(), "description", 255);
        Check.timeframe(body.expirationTimeframe(), "expirationTimeframe");
        Check.present(body.expirationTimeframeTimeUnit(), "expirationTimeframeTimeUnit");
        Check.optionalText(body.applicationInstructions(), "applicationInstructions", 2000);
        List<DocumentTemplateBody> docs = Check.present(body.documentTemplates(), "documentTemplates");
        for (DocumentTemplateBody d : docs) {
            checkDocument(d);
        }
        if (create) {
            Check.present(body.identityAttributes(), "identityAttributes");
        }
        List<String> codes = body.identityAttributes() == null ? null : codes(body.identityAttributes());
        UUID typeId = body.participantType().id();
        if (participantTypes.byId(typeId).isEmpty()) {
            throw ApiException.badRequest("Unknown participant type");
        }
        Set<UUID> ids = new HashSet<>();
        for (DocumentTemplateBody d : docs) {
            if (d.id() != null && !ids.add(d.id())) {
                throw ApiException.badRequest("documentTemplates contains the same id twice");
            }
            if (!mimeTypes.existsById(d.mimeType().id())) {
                throw ApiException.badRequest("Unknown mime type");
            }
        }
        return new Checked(typeId, docs, codes);
    }

    private static void checkDocument(DocumentTemplateBody d) {
        if (d == null) {
            throw ApiException.badRequest("documentTemplates must not contain null");
        }
        String name = Check.text(d.name(), "documentTemplates.name", 50);
        if (!DOC_NAME.matcher(name).matches()) {
            throw ApiException.badRequest("documentTemplates.name contains characters that are not allowed");
        }
        Check.text(d.description(), "documentTemplates.description", 255);
        Check.present(d.mandatory(), "documentTemplates.mandatory");
        if (d.mimeType() == null || d.mimeType().id() == null) {
            throw ApiException.badRequest("documentTemplates.mimeType.id is required");
        }
    }

    private void checkEidasDocuments(List<DocumentTemplateBody> docs) {
        long eidasDocs =
                docs.stream().filter(d -> d.type() == DocumentType.EIDAS).count();
        if (eidasDocs > 1) {
            throw ApiException.conflict(Messages.ONE_EIDAS_DOCUMENT);
        }
        if (eidasDocs > 0 && !props.eidasEnabled()) {
            throw ApiException.forbidden(Messages.EIDAS_DISABLED);
        }
    }

    private static void apply(TemplateEntity t, Checked c, TemplateBody body, Instant now) {
        t.participantTypeId = c.participantTypeId;
        t.description = body.description();
        t.expirationTimeframe = body.expirationTimeframe();
        t.expirationUnit = body.expirationTimeframeTimeUnit();
        t.applicationInstructions = body.applicationInstructions();
        t.updatedAt = now;
        if (c.codes != null) {
            t.identityAttributes.clear();
            t.identityAttributes.addAll(c.codes);
        }
    }

    private static DocumentTemplateEntity newDocument(DocumentTemplateBody d, DocumentType type, int pos, Instant now) {
        DocumentTemplateEntity e = new DocumentTemplateEntity();
        e.id = UUID.randomUUID();
        e.position = pos;
        e.name = d.name();
        e.description = d.description();
        e.mandatory = d.mandatory();
        e.mimeTypeId = d.mimeType().id();
        e.type = type;
        e.createdAt = now;
        e.updatedAt = now;
        return e;
    }

    // ---------- rules ----------

    private TemplateEntity template(UUID id) {
        return templates.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding procedure template"));
    }

    @Transactional(readOnly = true)
    public RuleListDto rules(UUID templateId, String[] sort) {
        Sort s = Paging.sort(sort, RULE_SORT, Sort.unsorted());
        TemplateEntity t = template(templateId);
        List<RuleEntity> list = new ArrayList<>(rules.findTopLevel(templateId));
        if (s.isSorted()) {
            list.sort(comparator(s));
        }
        return new RuleListDto(list.stream().map(r -> mapper.rule(r, t, true)).toList());
    }

    private static Comparator<RuleEntity> comparator(Sort sort) {
        Comparator<RuleEntity> cmp = null;
        for (Sort.Order o : sort) {
            Comparator<RuleEntity> c = switch (o.getProperty()) {
                case "name" -> Comparator.comparing((RuleEntity r) -> r.name);
                case "ruleType" -> Comparator.comparing((RuleEntity r) -> r.ruleType.name());
                case "createdAt" -> Comparator.comparing((RuleEntity r) -> r.createdAt);
                case "updatedAt" -> Comparator.comparing((RuleEntity r) -> r.updatedAt);
                case "validSince" ->
                    Comparator.comparing(
                            (RuleEntity r) -> r.validSince, Comparator.nullsFirst(Comparator.naturalOrder()));
                case "validTo" ->
                    Comparator.comparing((RuleEntity r) -> r.validTo, Comparator.nullsLast(Comparator.naturalOrder()));
                default -> Comparator.comparing((RuleEntity r) -> r.id);
            };
            if (o.isDescending()) {
                c = c.reversed();
            }
            cmp = cmp == null ? c : cmp.thenComparing(c);
        }
        return cmp;
    }

    @Transactional(readOnly = true)
    public RuleDto rule(UUID templateId, UUID ruleId) {
        TemplateEntity t = template(templateId);
        return mapper.rule(topLevel(templateId, ruleId), t, true);
    }

    private RuleEntity topLevel(UUID templateId, UUID ruleId) {
        if (!rules.isTopLevelOf(ruleId, templateId)) {
            throw ApiException.notFound("Validation rule");
        }
        return rules.findById(ruleId).orElseThrow(() -> ApiException.notFound("Validation rule"));
    }

    @Transactional
    public RuleDto createRule(UUID templateId, RuleBody body) {
        checkRuleShape(Check.present(body, "body"), true);
        TemplateEntity t = template(templateId);
        checkRuleRefs(body, t);
        List<RuleEntity> current = rules.findTopLevel(templateId);
        RuleEntity r = newRule(
                body, t, current.stream().mapToInt(x -> x.position + 1).max().orElse(0), now());
        rules.save(r);
        return mapper.rule(r, t, true);
    }

    @Transactional
    public RuleDto updateRule(UUID templateId, UUID ruleId, RuleBody body) {
        checkRuleShape(Check.present(body, "body"), true);
        TemplateEntity t = template(templateId);
        RuleEntity r = topLevel(templateId, ruleId);
        if (body.ruleType() != r.ruleType) {
            throw ApiException.badRequest(Messages.RULE_TYPE_IMMUTABLE);
        }
        checkRuleRefs(body, t);
        Instant now = now();
        fill(r, body, t, now);
        r.updatedAt = now;
        rules.save(r);
        return mapper.rule(r, t, true);
    }

    @Transactional
    public void deleteRule(UUID templateId, UUID ruleId) {
        template(templateId);
        RuleEntity r = topLevel(templateId, ruleId);
        rules.delete(r);
    }

    /** Replaces the whole list (D52, REG-001): with id updated, without id created, left out deleted. */
    @Transactional
    public RuleListDto replaceRules(UUID templateId, RulesBody body) {
        Check.present(body, "body");
        List<RuleBody> content = Check.present(body.content(), "content");
        for (RuleBody b : content) {
            checkRuleShape(Check.present(b, "content item"), true);
        }
        TemplateEntity t = template(templateId);
        Map<UUID, RuleEntity> existing = new HashMap<>();
        rules.findTopLevel(templateId).forEach(r -> existing.put(r.id, r));
        Set<UUID> seen = new HashSet<>();
        for (RuleBody b : content) {
            checkRuleRefs(b, t);
            if (b.id() != null && existing.containsKey(b.id())) {
                if (!seen.add(b.id())) {
                    throw ApiException.badRequest("content contains the same rule twice");
                }
                if (existing.get(b.id()).ruleType != b.ruleType()) {
                    throw ApiException.badRequest(Messages.RULE_TYPE_IMMUTABLE);
                }
            }
        }
        Instant now = now();
        List<RuleEntity> keep = new ArrayList<>();
        int pos = 0;
        for (RuleBody b : content) {
            RuleEntity r = b.id() == null ? null : existing.get(b.id());
            if (r != null) {
                fill(r, b, t, now);
                r.position = pos++;
                r.updatedAt = now;
            } else {
                r = newRule(b, t, pos++, now);
            }
            keep.add(r);
        }
        Set<UUID> keptIds = new HashSet<>();
        keep.forEach(r -> keptIds.add(r.id));
        for (RuleEntity old : existing.values()) {
            if (!keptIds.contains(old.id)) {
                rules.delete(old);
            }
        }
        rules.flush();
        rules.saveAll(keep);
        rules.flush();
        List<RuleEntity> stored = rules.findTopLevel(templateId);
        return new RuleListDto(stored.stream().map(r -> mapper.rule(r, t, true)).toList());
    }

    /** Field checks that need no store (D5 step 6). */
    void checkRuleShape(RuleBody b, boolean top) {
        Check.present(b.ruleType(), "ruleType");
        Check.text(b.name(), "name", 255);
        Check.text(b.description(), "description", 500);
        if (top) {
            Check.present(b.validSince(), "validSince");
        }
        if (b.validSince() != null && b.validTo() != null && !b.validTo().isAfter(b.validSince())) {
            throw ApiException.badRequest("validTo must be after validSince");
        }
        switch (b.ruleType()) {
            case DOCUMENT_PRESENCE_CHECK -> documentRef(b);
            case DOCUMENT_CONTENT_CHECK -> {
                documentRef(b);
                checkUri(b.validationUri());
            }
            case COMPOSITE -> {
                Check.present(b.strategy(), "strategy");
                List<RuleBody> children = Check.present(b.rules(), "rules");
                if (children.size() < 2) {
                    throw ApiException.badRequest("A composite rule needs at least 2 rules");
                }
                for (RuleBody c : children) {
                    checkRuleShape(Check.present(c, "rules item"), false);
                }
            }
            case EIDAS -> {
                documentRef(b);
                Check.present(b.eidasPersonType(), "eidasPersonType");
                Check.present(b.eidasAttributeCondition(), "eidasAttributeCondition");
                if (b.eidasAttribute() == null || b.eidasAttribute().id() == null) {
                    throw ApiException.badRequest("eidasAttribute.id is required");
                }
                if (b.eidasAttributeCondition() == EidasCondition.CONTAINS) {
                    Check.text(b.eidasAttributeValue(), "eidasAttributeValue", 2000);
                } else {
                    Check.optionalText(b.eidasAttributeValue(), "eidasAttributeValue", 2000);
                }
                if (eidas.byId(b.eidasAttribute().id()).isEmpty()) {
                    throw ApiException.badRequest("Unknown eIDAS attribute");
                }
            }
            default -> throw ApiException.badRequest("Unknown rule type");
        }
    }

    private static void documentRef(RuleBody b) {
        if (b.documentTemplate() == null || b.documentTemplate().id() == null) {
            throw ApiException.badRequest("documentTemplate.id is required");
        }
    }

    private static void checkUri(String uri) {
        String u = Check.text(uri, "validationUri", 2000).trim();
        try {
            URI parsed = new URI(u);
            String scheme = parsed.getScheme();
            if (scheme == null
                    || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || parsed.getHost() == null) {
                throw ApiException.badRequest("validationUri must be an http or https URI");
            }
        } catch (URISyntaxException e) {
            throw ApiException.badRequest("validationUri must be an http or https URI");
        }
    }

    /** Checks against the template: document references, and the eIDAS switch (D24, after the 404). */
    void checkRuleRefs(RuleBody b, TemplateEntity t) {
        if (b.ruleType() == RuleType.COMPOSITE) {
            for (RuleBody c : b.rules()) {
                checkRuleRefs(c, t);
            }
            return;
        }
        DocumentTemplateEntity doc = t.documents.stream()
                .filter(d -> d.id.equals(b.documentTemplate().id()))
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("Unknown document template for this onboarding template"));
        if (b.ruleType() == RuleType.EIDAS) {
            if (!props.eidasEnabled()) {
                throw ApiException.forbidden(Messages.EIDAS_DISABLED);
            }
            if (doc.type != DocumentType.EIDAS) {
                throw ApiException.badRequest("An eIDAS rule needs a document template of type eIDAS");
            }
        }
    }

    private RuleEntity newRule(RuleBody b, TemplateEntity t, int pos, Instant now) {
        RuleEntity r = new RuleEntity();
        r.id = UUID.randomUUID();
        r.position = pos;
        r.createdAt = now;
        r.updatedAt = now;
        fill(r, b, t, now);
        return r;
    }

    private void fill(RuleEntity r, RuleBody b, TemplateEntity t, Instant now) {
        r.templateId = t.id;
        r.ruleType = b.ruleType();
        r.name = b.name();
        r.description = b.description();
        r.validSince = b.validSince();
        r.validTo = b.validTo();
        r.active = b.active() == null || b.active();
        r.forApproval = Boolean.TRUE.equals(b.forApproval());
        r.required = Boolean.TRUE.equals(b.required());
        r.documentTemplateId =
                b.documentTemplate() == null ? null : b.documentTemplate().id();
        r.validationUri = b.ruleType() == RuleType.DOCUMENT_CONTENT_CHECK
                ? b.validationUri().trim()
                : null;
        r.strategy = b.ruleType() == RuleType.COMPOSITE ? b.strategy() : null;
        boolean e = b.ruleType() == RuleType.EIDAS;
        r.eidasPersonType = e ? b.eidasPersonType() : null;
        r.eidasAttributeId = e ? b.eidasAttribute().id() : null;
        r.eidasCondition = e ? b.eidasAttributeCondition() : null;
        r.eidasValue = e ? b.eidasAttributeValue() : null;
        if (b.ruleType() != RuleType.COMPOSITE) {
            r.documentTemplateId = b.documentTemplate().id();
        } else {
            r.documentTemplateId = null;
        }
        r.children.clear();
        if (b.ruleType() == RuleType.COMPOSITE) {
            int pos = 0;
            for (RuleBody c : b.rules()) {
                r.children.add(newRule(c, t, pos++, now));
            }
        }
    }
}
