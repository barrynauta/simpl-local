package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import eu.europa.ec.simpl.onboarding.domain.TimeUnit;
import eu.europa.ec.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.europa.ec.simpl.onboarding.persistence.MimeTypeEntity;
import eu.europa.ec.simpl.onboarding.persistence.MimeTypeRepository;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestRepository;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingTemplateEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingTemplateRepository;
import eu.europa.ec.simpl.onboarding.persistence.ParticipantTypeEntity;
import eu.europa.ec.simpl.onboarding.persistence.ParticipantTypeRepository;
import eu.europa.ec.simpl.onboarding.persistence.ValidationRuleRepository;
import eu.europa.ec.simpl.onboarding.web.ApiException;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Onboarding procedure templates with their document templates and identity attribute selection (D21 as amended, D12,
 * D17 amendment, D24, D57, CORRECTIONS.md).
 */
@Service
public class TemplateService {

    public static final String EIDAS_DISABLED = "eIDAS Login feature disabled";
    public static final String ONE_EIDAS =
            "There can be only one document template of type eIDAS for each onboarding template";

    private static final Pattern NAME = Pattern.compile("^[a-zA-Z0-9 _\\-.@+,=]{1,255}$");

    private final OnboardingTemplateRepository templates;
    private final ParticipantTypeRepository participantTypes;
    private final MimeTypeRepository mimeTypes;
    private final ValidationRuleRepository rules;
    private final OnboardingRequestRepository requests;
    private final OnboardingProperties properties;
    private final Clock clock;

    public TemplateService(
            OnboardingTemplateRepository templates,
            ParticipantTypeRepository participantTypes,
            MimeTypeRepository mimeTypes,
            ValidationRuleRepository rules,
            OnboardingRequestRepository requests,
            OnboardingProperties properties,
            Clock clock) {
        this.templates = templates;
        this.participantTypes = participantTypes;
        this.mimeTypes = mimeTypes;
        this.rules = rules;
        this.requests = requests;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<OnboardingTemplateEntity> list() {
        List<OnboardingTemplateEntity> all = templates.findAllByOrderByCreationTimestampAsc();
        all.forEach(t -> t.getDocumentTemplates().size());
        return all;
    }

    /** The template, or empty for an unknown id (GET answers 204, D5 as amended). */
    @Transactional(readOnly = true)
    public Optional<OnboardingTemplateEntity> find(UUID id) {
        Optional<OnboardingTemplateEntity> t = templates.findById(id);
        t.ifPresent(x -> {
            x.getDocumentTemplates().size();
            x.getIdentityAttributes().size();
        });
        return t;
    }

    @Transactional(readOnly = true)
    public OnboardingTemplateEntity get(UUID id) {
        return find(id).orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
    }

    @Transactional
    public OnboardingTemplateEntity create(Dtos.TemplateInput body) {
        if (body == null) {
            throw ApiException.badRequest("The request body is required");
        }
        ParticipantTypeEntity type = participantType(body.participantType(), true);
        if (templates.findByParticipantType(type.getValue()).isPresent()) {
            throw ApiException.conflict(
                    "An onboarding procedure template for participant type " + type.getValue() + " already exists");
        }
        if (body.identityAttributes() == null) {
            throw ApiException.badRequest("identityAttributes is required");
        }
        Instant now = clock.instant();
        OnboardingTemplateEntity t = new OnboardingTemplateEntity(UUID.randomUUID(), now);
        t.setParticipantType(type.getValue());
        applyScalars(t, body);
        t.replaceIdentityAttributes(codes(body.identityAttributes()));
        applyDocumentTemplates(t, body.documentTemplates(), true, now);
        return templates.save(t);
    }

    @Transactional
    public OnboardingTemplateEntity update(UUID id, Dtos.TemplateInput body) {
        OnboardingTemplateEntity t = get(id);
        if (body == null) {
            throw ApiException.badRequest("The request body is required");
        }
        if (body.participantType() != null) {
            ParticipantTypeEntity type = participantType(body.participantType(), true);
            templates
                    .findByParticipantType(type.getValue())
                    .filter(other -> !other.getId().equals(id))
                    .ifPresent(other -> {
                        throw ApiException.conflict("An onboarding procedure template for participant type "
                                + type.getValue() + " already exists");
                    });
            t.setParticipantType(type.getValue());
        }
        Instant now = clock.instant();
        applyScalars(t, body);
        if (body.identityAttributes() != null) {
            t.replaceIdentityAttributes(codes(body.identityAttributes()));
        }
        applyDocumentTemplates(t, body.documentTemplates(), false, now);
        t.touch(now);
        templates.flush();
        return t;
    }

    @Transactional
    public void delete(UUID id) {
        OnboardingTemplateEntity t = get(id);
        if (requests.existsByTemplateId(id)) {
            throw ApiException.conflict("The onboarding procedure template is used by onboarding requests");
        }
        rules.deleteAll(rules.findByTemplateIdAndParentIsNull(id, Sort.unsorted()));
        rules.flush();
        templates.delete(t);
    }

    @Transactional(readOnly = true)
    public List<String> identityAttributes(UUID id) {
        return List.copyOf(get(id).getIdentityAttributes());
    }

    @Transactional
    public void replaceIdentityAttributes(UUID id, List<Dtos.IdentityAttribute> body) {
        OnboardingTemplateEntity t = get(id);
        if (body == null) {
            throw ApiException.badRequest("The request body is required");
        }
        t.replaceIdentityAttributes(codes(body));
        t.touch(clock.instant());
    }

    // ----- helpers -----

    public ParticipantTypeEntity participantType(Dtos.ParticipantTypeRef ref, boolean required) {
        if (ref == null
                || ref.id() == null && (ref.value() == null || ref.value().isBlank())) {
            if (required) {
                throw ApiException.badRequest("participantType is required");
            }
            return null;
        }
        Optional<ParticipantTypeEntity> found = ref.id() != null
                ? participantTypes.findById(ref.id())
                : participantTypes.findByValue(ref.value().trim().toUpperCase(Locale.ROOT));
        return found.orElseThrow(() -> ApiException.badRequest("Unknown participant type"));
    }

    private void applyScalars(OnboardingTemplateEntity t, Dtos.TemplateInput body) {
        if (body.description() != null && body.description().length() > 255) {
            throw ApiException.badRequest("description must be at most 255 characters");
        }
        t.setDescription(body.description());
        if (body.expirationTimeframe() == null) {
            throw ApiException.badRequest("expirationTimeframe is required");
        }
        t.setExpirationTimeframe(timeframe(body.expirationTimeframe()));
        t.setExpirationTimeframeTimeUnit(timeUnit(body.expirationTimeframeTimeUnit(), true));
        if (body.applicationInstructions() != null
                && body.applicationInstructions().length() > 2000) {
            throw ApiException.badRequest("applicationInstructions must be at most 2000 characters");
        }
        t.setApplicationInstructions(body.applicationInstructions());
    }

    public static long timeframe(Long value) {
        if (value == null || value < 0 || value > 1000) {
            throw ApiException.badRequest("expirationTimeframe must be between 0 and 1000");
        }
        return value;
    }

    public static TimeUnit timeUnit(String value, boolean required) {
        if (value == null) {
            if (required) {
                throw ApiException.badRequest("expirationTimeframeTimeUnit is required");
            }
            return null;
        }
        try {
            return TimeUnit.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("expirationTimeframeTimeUnit must be one of HOUR, DAY, YEAR");
        }
    }

    public static List<String> codes(List<Dtos.IdentityAttribute> attrs) {
        Set<String> out = new LinkedHashSet<>();
        for (Dtos.IdentityAttribute a : attrs) {
            if (a == null || a.code() == null || a.code().isBlank()) {
                throw ApiException.badRequest("Every identity attribute needs a code");
            }
            if (a.code().length() > 255) {
                throw ApiException.badRequest("An identity attribute code must be at most 255 characters");
            }
            out.add(a.code().trim());
        }
        return new ArrayList<>(out);
    }

    private void applyDocumentTemplates(
            OnboardingTemplateEntity t, List<Dtos.DocumentTemplateInput> input, boolean creating, Instant now) {
        if (input == null) {
            if (creating) {
                input = List.of();
            } else {
                throw ApiException.badRequest("documentTemplates is required");
            }
        }
        Map<UUID, DocumentTemplateEntity> existing = new HashMap<>();
        for (DocumentTemplateEntity d : t.getDocumentTemplates()) {
            existing.put(d.getId(), d);
        }
        List<DocumentTemplateEntity> result = new ArrayList<>();
        int eidasCount = 0;
        for (Dtos.DocumentTemplateInput in : input) {
            if (in == null) {
                throw ApiException.badRequest("A document template is empty");
            }
            DocumentTemplateEntity current = in.id() == null ? null : existing.get(in.id());
            DocumentType type = documentType(in.type());
            if (current != null) {
                if (type != null && type != current.getType()) {
                    throw ApiException.badRequest("The type of an existing document template cannot be changed");
                }
                type = current.getType();
            } else if (type == null) {
                if (creating) {
                    type = DocumentType.UPLOAD;
                } else {
                    throw ApiException.badRequest("The type of a new document template is required");
                }
            }
            if (type == DocumentType.EIDAS) {
                if (!properties.eidasEnabled()) {
                    throw ApiException.forbidden(EIDAS_DISABLED);
                }
                eidasCount++;
            }
            String name = in.name();
            if (name == null || name.isBlank()) {
                throw ApiException.badRequest("The document template name is required");
            }
            if (name.length() > 50 || !NAME.matcher(name).matches()) {
                throw ApiException.badRequest("The document template name must be 1 to 50 characters of letters, "
                        + "digits, space and _-.@+,=");
            }
            if (in.description() != null && in.description().length() > 255) {
                throw ApiException.badRequest("The document template description must be at most 255 characters");
            }
            if (in.mimeType() == null || in.mimeType().id() == null) {
                throw ApiException.badRequest("The document template mime type is required");
            }
            MimeTypeEntity mime = mimeTypes
                    .findById(in.mimeType().id())
                    .orElseThrow(() -> ApiException.badRequest("Unknown mime type"));
            DocumentTemplateEntity d =
                    current != null ? current : new DocumentTemplateEntity(UUID.randomUUID(), t, type, now);
            d.update(name, in.description(), in.mandatory() != null && in.mandatory(), mime, now);
            if (result.contains(d)) {
                throw ApiException.badRequest("A document template appears twice");
            }
            result.add(d);
        }
        if (eidasCount > 1) {
            throw ApiException.conflict(ONE_EIDAS);
        }
        for (DocumentTemplateEntity old : existing.values()) {
            if (!result.contains(old) && rules.isDocumentTemplateUsed(old.getId())) {
                throw ApiException.unprocessable(
                        "The document template '" + old.getName() + "' is used by a validation rule");
            }
        }
        t.getDocumentTemplates().clear();
        for (int i = 0; i < result.size(); i++) {
            result.get(i).setPosition(i);
            t.getDocumentTemplates().add(result.get(i));
        }
    }

    private static DocumentType documentType(String value) {
        if (value == null) {
            return null;
        }
        try {
            return DocumentType.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("The document template type must be UPLOAD or EIDAS");
        }
    }
}
