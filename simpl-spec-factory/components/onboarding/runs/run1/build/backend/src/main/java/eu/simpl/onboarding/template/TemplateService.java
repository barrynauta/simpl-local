package eu.simpl.onboarding.template;

import eu.simpl.onboarding.api.Bodies.DocumentTemplateBody;
import eu.simpl.onboarding.api.Bodies.IdentityAttributeBody;
import eu.simpl.onboarding.api.Bodies.TemplateBody;
import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.TemplateDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.common.ProblemType;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.PlainText;
import eu.simpl.onboarding.domain.RuleDefinition;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.MimeTypeRepository;
import eu.simpl.onboarding.persistence.RequestRepository;
import eu.simpl.onboarding.persistence.TemplateEntity;
import eu.simpl.onboarding.persistence.TemplateRepository;
import eu.simpl.onboarding.persistence.ValidationRuleEntity;
import eu.simpl.onboarding.persistence.ValidationRuleRepository;
import eu.simpl.onboarding.request.RequestService;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Onboarding procedure templates and their document templates and identity attributes (decision D21). */
@Service
public class TemplateService {

    private final TemplateRepository templates;
    private final MimeTypeRepository mimeTypes;
    private final ValidationRuleRepository rules;
    private final RequestRepository requests;
    private final RequestService requestService;
    private final TemplateMapper mapper;
    private final BusinessLog businessLog;
    private final OnboardingProperties properties;
    private final JsonMapper json;
    private final TransactionTemplate tx;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public TemplateService(
            TemplateRepository templates,
            MimeTypeRepository mimeTypes,
            ValidationRuleRepository rules,
            RequestRepository requests,
            RequestService requestService,
            TemplateMapper mapper,
            BusinessLog businessLog,
            OnboardingProperties properties,
            JsonMapper json,
            TransactionTemplate tx,
            Clock clock) {
        this.templates = templates;
        this.mimeTypes = mimeTypes;
        this.rules = rules;
        this.requests = requests;
        this.requestService = requestService;
        this.mapper = mapper;
        this.businessLog = businessLog;
        this.properties = properties;
        this.json = json;
        this.tx = tx;
        this.clock = clock;
    }

    public List<TemplateDto> list() {
        return tx.execute(status -> templates.findAll().stream()
                .sorted(Comparator.comparing(TemplateEntity::getParticipantType))
                .map(mapper::template)
                .toList());
    }

    public TemplateDto get(UUID id) {
        return tx.execute(status -> mapper.template(load(id)));
    }

    TemplateEntity load(UUID id) {
        return templates
                .findById(id)
                .orElseThrow(() -> ApiException.notFound("The onboarding procedure template does not exist"));
    }

    public TemplateDto create(TemplateBody body, CurrentUser user) {
        ParticipantType type = checkBody(body, true);
        try {
            return tx.execute(status -> {
                if (templates.findByParticipantType(type).isPresent()) {
                    throw new ApiException(
                            ProblemType.DUPLICATE_RESOURCE,
                            "An onboarding procedure template already exists for this participant type");
                }
                Instant now = clock.instant();
                TemplateEntity template = new TemplateEntity(UUID.randomUUID(), now);
                apply(template, body, type, now);
                templates.saveAndFlush(template);
                log(template, user, "created");
                return mapper.template(template);
            });
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(
                    ProblemType.DUPLICATE_RESOURCE,
                    "An onboarding procedure template already exists for this participant type");
        }
    }

    public TemplateDto update(UUID id, TemplateBody body, CurrentUser user) {
        ParticipantType type = checkBody(body, false);
        try {
            return tx.execute(status -> {
                TemplateEntity template = load(id);
                if (!properties.eidasEnabled() && hasEidasSlot(body)) {
                    throw new ApiException(ProblemType.FEATURE_DISABLED, Messages.EIDAS_DISABLED);
                }
                if (type != template.getParticipantType()
                        && templates.findByParticipantType(type).isPresent()) {
                    throw new ApiException(
                            ProblemType.DUPLICATE_RESOURCE,
                            "An onboarding procedure template already exists for this participant type");
                }
                Instant now = clock.instant();
                apply(template, body, type, now);
                template.touch(now);
                templates.saveAndFlush(template);
                log(template, user, "updated");
                return mapper.template(template);
            });
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, "The change conflicts with existing data");
        }
    }

    public void delete(UUID id, CurrentUser user) {
        tx.executeWithoutResult(status -> {
            TemplateEntity template = load(id);
            if (requests.existsByTemplateId(id)) {
                throw new ApiException(
                        ProblemType.RESOURCE_IN_USE, "An onboarding request still references the template");
            }
            rules.deleteAll(rules.findByTemplateId(id));
            templates.delete(template);
            templates.flush();
            log(template, user, "deleted");
        });
    }

    public List<IdentityAttributeDto> identityAttributes(UUID id) {
        return tx.execute(status -> load(id).getIdentityAttributes().stream()
                .map(IdentityAttributeDto::new)
                .toList());
    }

    public void replaceIdentityAttributes(UUID id, List<IdentityAttributeBody> body, CurrentUser user) {
        List<String> codes = RequestService.distinctCodes(body);
        tx.executeWithoutResult(status -> load(id));
        requestService.checkCatalogue(codes);
        tx.executeWithoutResult(status -> {
            TemplateEntity template = load(id);
            template.replaceIdentityAttributes(codes);
            template.touch(clock.instant());
            log(template, user, "identityAttributesUpdated");
        });
    }

    // ------------------------------------------------------------------ checks

    /** Body checks without stored data (decision D5 step 6) and the eIDAS feature switch on POST. */
    private ParticipantType checkBody(TemplateBody body, boolean create) {
        ParticipantType type = ParticipantType.fromId(body.participantType().id())
                .orElseThrow(() -> ApiException.invalid("'participantType.id' is not a known participant type"));
        if (!PlainText.isPlainText(body.description())) {
            throw ApiException.invalid("'description' must be plain text");
        }
        if (body.applicationInstructions() != null && !PlainText.isPlainText(body.applicationInstructions())) {
            throw ApiException.invalid("'applicationInstructions' must be plain text");
        }
        Set<UUID> ids = new HashSet<>();
        for (DocumentTemplateBody slot : body.documentTemplates()) {
            checkSlot(slot, ids, create);
        }
        if (create) {
            checkEidasSlots(body);
        }
        return type;
    }

    private static void checkSlot(DocumentTemplateBody slot, Set<UUID> ids, boolean create) {
        if (!PlainText.isPlainText(slot.description())) {
            throw ApiException.invalid("'documentTemplates.description' must be plain text");
        }
        if (slot.id() != null && !ids.add(slot.id())) {
            throw ApiException.invalid("A document template id appears twice");
        }
        if (!create && slot.id() == null && slot.type() == null) {
            throw ApiException.invalid("'documentTemplates.type' is required for a new document template");
        }
    }

    private void checkEidasSlots(TemplateBody body) {
        long eidasSlots = body.documentTemplates().stream()
                .filter(s -> s.type() == DocumentType.EIDAS)
                .count();
        if (eidasSlots > 0 && !properties.eidasEnabled()) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, Messages.EIDAS_DISABLED);
        }
        if (eidasSlots > 1) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, Messages.ONE_EIDAS_TEMPLATE);
        }
    }

    private static boolean hasEidasSlot(TemplateBody body) {
        return body.documentTemplates().stream().anyMatch(s -> s.type() == DocumentType.EIDAS);
    }

    private void apply(TemplateEntity template, TemplateBody body, ParticipantType type, Instant now) {
        template.setParticipantType(type);
        template.setDescription(body.description());
        String instructions = body.applicationInstructions();
        template.setApplicationInstructions(instructions == null || instructions.isBlank() ? null : instructions);
        template.setExpirationTimeframe(body.expirationTimeframe().intValue());
        template.setExpirationUnit(body.expirationTimeframeTimeUnit());
        template.replaceIdentityAttributes(RequestService.distinctCodes(body.identityAttributes()));
        applySlots(template, body.documentTemplates(), now);
    }

    private void applySlots(TemplateEntity template, List<DocumentTemplateBody> slots, Instant now) {
        Map<UUID, DocumentTemplateEntity> existing = new HashMap<>();
        template.getDocumentTemplates().forEach(d -> existing.put(d.getId(), d));
        List<DocumentTemplateEntity> result = new ArrayList<>();
        for (DocumentTemplateBody slot : slots) {
            MimeTypeEntity mime = mimeTypes
                    .findById(slot.mimeType().id())
                    .orElseThrow(() -> ApiException.invalid("'mimeType.id' is not a known mime type"));
            DocumentTemplateEntity entity = slotEntity(template, slot, existing, now);
            entity.update(slot.name().trim(), slot.description(), slot.mandatory(), mime, result.size(), now);
            result.add(entity);
        }
        if (result.stream().filter(d -> d.getType() == DocumentType.EIDAS).count() > 1) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, Messages.ONE_EIDAS_TEMPLATE);
        }
        checkRemovedSlotsUnused(template, existing.keySet());
        template.getDocumentTemplates().clear();
        template.getDocumentTemplates().addAll(result);
    }

    private static DocumentTemplateEntity slotEntity(
            TemplateEntity template,
            DocumentTemplateBody slot,
            Map<UUID, DocumentTemplateEntity> existing,
            Instant now) {
        if (slot.id() == null) {
            DocumentType type = slot.type() == null ? DocumentType.UPLOAD : slot.type();
            return new DocumentTemplateEntity(UUID.randomUUID(), template, type, now);
        }
        DocumentTemplateEntity entity = existing.remove(slot.id());
        if (entity == null) {
            throw ApiException.invalid("'documentTemplates.id' is not a document template of this template");
        }
        if (slot.type() != null && slot.type() != entity.getType()) {
            throw ApiException.invalid("The type of an existing document template cannot be changed");
        }
        return entity;
    }

    private void checkRemovedSlotsUnused(TemplateEntity template, Set<UUID> removed) {
        if (removed.isEmpty()) {
            return;
        }
        Set<UUID> used = usedSlots(template.getId());
        if (removed.stream().anyMatch(used::contains)) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE, "A validation rule uses the removed document template");
        }
    }

    private Set<UUID> usedSlots(UUID templateId) {
        if (templateId == null) {
            return Set.of();
        }
        Set<UUID> used = new HashSet<>();
        for (ValidationRuleEntity rule : rules.findByTemplateId(templateId)) {
            used.addAll(
                    json.readValue(rule.getDefinition(), RuleDefinition.class).documentTemplateIds());
        }
        return used;
    }

    private void log(TemplateEntity template, CurrentUser user, String change) {
        businessLog
                .entry(BusinessLog.TEMPLATE_CHANGED, BusinessLog.Actor.user(user.username()))
                .with("templateId", template.getId())
                .with("participantType", template.getParticipantType().name())
                .with("change", change)
                .log();
    }
}
