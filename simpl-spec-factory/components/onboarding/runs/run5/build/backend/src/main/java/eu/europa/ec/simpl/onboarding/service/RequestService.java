package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.client.EidasUserInfoClient;
import eu.europa.ec.simpl.onboarding.client.SecurityAttributesClient;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.eidas.EidasDocumentParser;
import eu.europa.ec.simpl.onboarding.logging.BusinessLog;
import eu.europa.ec.simpl.onboarding.persistence.CommentEntity;
import eu.europa.ec.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.europa.ec.simpl.onboarding.persistence.MimeTypeEntity;
import eu.europa.ec.simpl.onboarding.persistence.MimeTypeRepository;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestRepository;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingTemplateEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingTemplateRepository;
import eu.europa.ec.simpl.onboarding.persistence.ParticipantTypeEntity;
import eu.europa.ec.simpl.onboarding.persistence.RequestDocumentEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleSnapshotEntity;
import eu.europa.ec.simpl.onboarding.persistence.ValidationRuleEntity;
import eu.europa.ec.simpl.onboarding.persistence.ValidationRuleRepository;
import eu.europa.ec.simpl.onboarding.web.ApiException;
import eu.europa.ec.simpl.onboarding.web.Caller;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/** Onboarding requests outside the status workflow (D6, D10, D11, D13, D14, D15, D17, D18, D24, D34, D53, D54). */
@Service
public class RequestService {

    public static final String DUPLICATE_ORG =
            "It is not possible to create multiple onboarding requests with the same organisation name";
    public static final String ONLY_EIDAS_TYPE = "This operation is allowed only on a document of type eIDAS";
    public static final String ONLY_EIDAS_LOGIN = "Only users authenticated via eIDAS can upload this document";

    public static final Map<String, String> SORT_FIELDS = Map.ofEntries(
            Map.entry("creationTimestamp", "creationTimestamp"),
            Map.entry("updateTimestamp", "updateTimestamp"),
            Map.entry("lastStatusUpdateTimestamp", "lastStatusUpdateTimestamp"),
            Map.entry("organization", "organization"),
            Map.entry("status", "status"),
            Map.entry("contactEmail", "contactEmail"),
            Map.entry("email", "applicantEmail"),
            Map.entry("applicant.email", "applicantEmail"),
            Map.entry("participantType", "participantType"),
            Map.entry("id", "id"));

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Set<RequestStatus> FINAL = EnumSet.of(RequestStatus.APPROVED, RequestStatus.REJECTED);

    private final OnboardingRequestRepository requests;
    private final OnboardingTemplateRepository templates;
    private final ValidationRuleRepository rules;
    private final MimeTypeRepository mimeTypes;
    private final TemplateService templateService;
    private final SecurityAttributesClient sap;
    private final EidasUserInfoClient eidasClient;
    private final EidasDocumentParser eidasParser;
    private final BusinessLog businessLog;
    private final OnboardingProperties properties;
    private final ObjectMapper mapper;
    private final Clock clock;

    public RequestService(
            OnboardingRequestRepository requests,
            OnboardingTemplateRepository templates,
            ValidationRuleRepository rules,
            MimeTypeRepository mimeTypes,
            TemplateService templateService,
            SecurityAttributesClient sap,
            EidasUserInfoClient eidasClient,
            EidasDocumentParser eidasParser,
            BusinessLog businessLog,
            OnboardingProperties properties,
            ObjectMapper mapper,
            Clock clock) {
        this.requests = requests;
        this.templates = templates;
        this.rules = rules;
        this.mimeTypes = mimeTypes;
        this.templateService = templateService;
        this.sap = sap;
        this.eidasClient = eidasClient;
        this.eidasParser = eidasParser;
        this.businessLog = businessLog;
        this.properties = properties;
        this.mapper = mapper;
        this.clock = clock;
    }

    // ----- access -----

    /** Loads a request the caller may reach: the NOTARY every request, anyone else only their own (D6). */
    public OnboardingRequestEntity access(UUID id, Caller caller) {
        OnboardingRequestEntity r =
                requests.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding request not found"));
        if (caller.actsAsApplicant() && !caller.subject().equals(r.getApplicantId())) {
            throw ApiException.notFound("Onboarding request not found");
        }
        return r;
    }

    private static RequestDocumentEntity document(OnboardingRequestEntity r, UUID documentId) {
        return r.getDocuments().stream()
                .filter(d -> d.getId().equals(documentId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Document not found"));
    }

    // ----- create -----

    @Transactional
    public OnboardingRequestEntity create(Caller caller, Dtos.CreateRequestInput body) {
        if (body == null) {
            throw ApiException.badRequest("The request body is required");
        }
        String organization =
                body.organization() == null ? "" : body.organization().trim();
        if (organization.isEmpty() || organization.length() > 255) {
            throw ApiException.badRequest("organization is required (1 to 255 characters)");
        }
        String contactEmail =
                body.contactEmail() == null ? "" : body.contactEmail().trim();
        if (contactEmail.isEmpty()
                || contactEmail.length() > 255
                || !EMAIL.matcher(contactEmail).matches()) {
            throw ApiException.badRequest("contactEmail must be a valid e-mail address");
        }
        OnboardingTemplateEntity template;
        if (body.onboardingProcedureTemplate() != null
                && body.onboardingProcedureTemplate().id() != null) {
            template = templates
                    .findById(body.onboardingProcedureTemplate().id())
                    .orElseThrow(() -> ApiException.badRequest("Unknown onboarding procedure template"));
        } else {
            ParticipantTypeEntity type = templateService.participantType(body.participantType(), true);
            template = templates
                    .findByParticipantType(type.getValue())
                    .orElseThrow(() -> ApiException.badRequest(
                            "No onboarding procedure template exists for participant type " + type.getValue()));
        }
        String orgKey = organization.toLowerCase(Locale.ROOT);
        boolean duplicate = requests.findByApplicantId(caller.subject()).stream()
                .anyMatch(
                        o -> o.getOrganization().trim().toLowerCase(Locale.ROOT).equals(orgKey));
        if (duplicate) {
            throw ApiException.conflict(DUPLICATE_ORG);
        }
        Instant now = clock.instant();
        OnboardingRequestEntity r = new OnboardingRequestEntity(UUID.randomUUID(), now);
        r.setApplicant(caller.subject(), caller.username(), caller.firstName(), caller.lastName(), caller.email());
        r.setOrganization(organization);
        r.setContactEmail(contactEmail);
        r.setParticipantType(template.getParticipantType());
        r.setTemplateId(template.getId());
        r.setApplicationInstructions(template.getApplicationInstructions());
        r.setExpirationTimeframe(template.getExpirationTimeframe());
        r.setExpirationTimeframeTimeUnit(template.getExpirationTimeframeTimeUnit());
        r.replaceIdentityAttributes(new ArrayList<>(template.getIdentityAttributes()));
        Map<UUID, UUID> slotByTemplate = new HashMap<>();
        int position = 0;
        for (DocumentTemplateEntity dt : template.getDocumentTemplates()) {
            RequestDocumentEntity d = new RequestDocumentEntity(UUID.randomUUID(), r, position++, now);
            d.copyTemplate(dt);
            r.getDocuments().add(d);
            slotByTemplate.put(dt.getId(), d.getId());
        }
        snapshotRules(r, template, slotByTemplate, now);
        OnboardingRequestEntity saved = requests.save(r);
        businessLog.created(saved, new BusinessLog.Actor(caller.subject()));
        return saved;
    }

    private void snapshotRules(
            OnboardingRequestEntity r, OnboardingTemplateEntity template, Map<UUID, UUID> slots, Instant now) {
        List<ValidationRuleEntity> topLevel =
                rules.findByTemplateIdAndParentIsNull(template.getId(), Sort.by("position", "creationTimestamp"));
        int position = 0;
        for (ValidationRuleEntity rule : topLevel) {
            if (!rule.isActiveAndValidAt(now)) {
                continue;
            }
            RuleDefinition def = definition(rule, slots);
            RuleSnapshotEntity s = new RuleSnapshotEntity(
                    UUID.randomUUID(),
                    r,
                    position++,
                    rule.getId(),
                    rule.getRuleType(),
                    rule.getName(),
                    rule.getDescription(),
                    rule.isRequired(),
                    rule.isForApproval(),
                    def.documentId(),
                    def.documentIds(),
                    mapper.writeValueAsString(def));
            s.setExecution(new RuleExecutionEntity(UUID.randomUUID(), s));
            r.getRuleSnapshots().add(s);
        }
    }

    private static RuleDefinition definition(ValidationRuleEntity rule, Map<UUID, UUID> slots) {
        UUID documentId = rule.getDocumentTemplate() == null
                ? null
                : slots.get(rule.getDocumentTemplate().getId());
        List<RuleDefinition> children = rule.getChildren().isEmpty()
                ? null
                : rule.getChildren().stream().map(c -> definition(c, slots)).toList();
        return new RuleDefinition(
                rule.getRuleType(),
                rule.getName(),
                documentId,
                rule.getValidationUri(),
                rule.getStrategy(),
                children,
                rule.getEidasAttributeId(),
                rule.getEidasPersonType(),
                rule.getEidasAttributeCondition(),
                rule.getEidasAttributeValue());
    }

    // ----- read -----

    @Transactional(readOnly = true)
    public OnboardingRequestEntity get(UUID id, Caller caller) {
        return initialise(access(id, caller));
    }

    public static OnboardingRequestEntity initialise(OnboardingRequestEntity r) {
        r.getDocuments().size();
        r.getComments().size();
        r.getIdentityAttributes().size();
        r.getRuleSnapshots().forEach(s -> {
            if (s.getExecution() != null) {
                s.getExecution().getStatus();
            }
        });
        return r;
    }

    @Transactional(readOnly = true)
    public Page<OnboardingRequestEntity> search(Caller caller, Map<String, String> filter, Pageable pageable) {
        List<Specification<OnboardingRequestEntity>> specs = new ArrayList<>();
        if (caller.actsAsApplicant()) {
            String sub = caller.subject();
            specs.add((root, q, cb) -> cb.equal(root.get("applicantId"), sub));
        }
        String status = filter.get("status");
        if (status != null && !status.isBlank()) {
            RequestStatus s;
            try {
                s = RequestStatus.valueOf(status.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
            } catch (IllegalArgumentException e) {
                throw ApiException.badRequest("Unknown status filter value");
            }
            specs.add((root, q, cb) -> cb.equal(root.get("status"), s));
        }
        String email = filter.get("email");
        if (email != null && !email.isBlank()) {
            String e = email.trim().toLowerCase(Locale.ROOT);
            specs.add((root, q, cb) -> cb.equal(cb.lower(root.get("applicantEmail")), e));
        }
        String organization = filter.get("organization");
        if (organization != null && !organization.isBlank()) {
            String pattern = "%" + escapeLike(organization.trim().toLowerCase(Locale.ROOT)) + "%";
            specs.add((root, q, cb) -> cb.like(cb.lower(root.get("organization")), pattern, '\\'));
        }
        range(specs, filter, "creationTimestamp");
        range(specs, filter, "updateTimestamp");
        range(specs, filter, "lastStatusUpdateTimestamp");
        Specification<OnboardingRequestEntity> spec = Specification.allOf(specs);
        Page<OnboardingRequestEntity> page = requests.findAll(spec, pageable);
        page.getContent().forEach(RequestService::initialise);
        return page;
    }

    private static void range(
            List<Specification<OnboardingRequestEntity>> specs, Map<String, String> filter, String field) {
        Instant from = instant(filter.get(field + "From"), field + "From");
        Instant to = instant(filter.get(field + "To"), field + "To");
        if (from != null) {
            specs.add((root, q, cb) -> cb.greaterThanOrEqualTo(root.get(field), from));
        }
        if (to != null) {
            specs.add((root, q, cb) -> cb.lessThanOrEqualTo(root.get(field), to));
        }
    }

    private static Instant instant(String value, String name) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value.trim()).toInstant();
        } catch (DateTimeParseException e) {
            try {
                return Instant.parse(value.trim());
            } catch (DateTimeParseException e2) {
                try {
                    return java.time.LocalDate.parse(value.trim())
                            .atStartOfDay(java.time.ZoneOffset.UTC)
                            .toInstant();
                } catch (DateTimeParseException e3) {
                    throw ApiException.badRequest(name + " must be an ISO 8601 date-time");
                }
            }
        }
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    // ----- update (D6, D12 as settled, D18 as amended, REG-011) -----

    @Transactional
    public OnboardingRequestEntity update(UUID id, Caller caller, Dtos.UpdateRequestInput body) {
        if (body == null
                || body.expirationTimeframe() == null
                        && body.expirationTimeframeTimeUnit() == null
                        && body.credentialId() == null) {
            throw ApiException.badRequest(
                    "No supported field to update: expirationTimeframe, expirationTimeframeTimeUnit or credentialId");
        }
        boolean timeframe = body.expirationTimeframe() != null || body.expirationTimeframeTimeUnit() != null;
        if (timeframe && caller.actsAsApplicant()) {
            throw ApiException.badRequest("An applicant may only set credentialId");
        }
        Long value = body.expirationTimeframe() == null ? null : TemplateService.timeframe(body.expirationTimeframe());
        var unit = TemplateService.timeUnit(body.expirationTimeframeTimeUnit(), false);
        String credentialId = body.credentialId() == null ? null : credentialId(body.credentialId());
        OnboardingRequestEntity r = access(id, caller);
        if (value != null) {
            r.setExpirationTimeframe(value);
        }
        if (unit != null) {
            r.setExpirationTimeframeTimeUnit(unit);
        }
        if (credentialId != null) {
            r.setCredentialId(credentialId);
        }
        r.touch(clock.instant());
        requests.flush();
        return initialise(r);
    }

    /** base58btc (Bitcoin alphabet, no multibase prefix) decoding to exactly 48 bytes (D18). */
    public static String credentialId(String value) {
        String v = value.trim();
        if (v.isEmpty() || v.length() > 255) {
            throw ApiException.badRequest("credentialId must be a base58btc string of a 48-byte value");
        }
        byte[] decoded;
        try {
            decoded = Base58.decode(v);
        } catch (RuntimeException e) {
            throw ApiException.badRequest("credentialId must be a base58btc string of a 48-byte value");
        }
        if (decoded.length != 48) {
            throw ApiException.badRequest("credentialId must be a base58btc string of a 48-byte value");
        }
        return v;
    }

    // ----- comments (D10, D25, D77) -----

    @Transactional
    public OnboardingRequestEntity addComment(UUID id, Caller caller, Dtos.CommentInput body) {
        if (body == null || body.content() == null || body.content().isBlank()) {
            throw ApiException.badRequest("The comment content is required");
        }
        if (body.content().length() > 5000) {
            throw ApiException.badRequest("The comment content must be at most 5000 characters");
        }
        OnboardingRequestEntity r = access(id, caller);
        RequestStatus allowed = caller.isNotary() ? RequestStatus.IN_REVIEW : RequestStatus.IN_PROGRESS;
        if (r.getStatus() != allowed) {
            throw ApiException.invalidState();
        }
        Instant now = clock.instant();
        String author = caller.username() != null ? caller.username() : caller.subject();
        r.getComments().add(new CommentEntity(UUID.randomUUID(), r, author, body.content(), now));
        r.touch(now);
        requests.flush();
        return initialise(r);
    }

    // ----- documents (D10, D11, D54) -----

    @Transactional
    public OnboardingRequestEntity requestAdditionalDocument(
            UUID id, Caller caller, Dtos.AdditionalDocumentInput body) {
        if (body == null || body.description() == null || body.description().isBlank()) {
            throw ApiException.badRequest("The document description is required");
        }
        if (body.description().length() > 255) {
            throw ApiException.badRequest("The document description must be at most 255 characters");
        }
        if (body.mimeType() == null || body.mimeType().id() == null) {
            throw ApiException.badRequest("The mime type is required");
        }
        MimeTypeEntity mime = mimeTypes
                .findById(body.mimeType().id())
                .orElseThrow(() -> ApiException.badRequest("Unknown mime type"));
        OnboardingRequestEntity r = access(id, caller);
        if (r.getStatus() != RequestStatus.IN_REVIEW) {
            throw ApiException.invalidState();
        }
        Instant now = clock.instant();
        int position = r.getDocuments().stream()
                        .mapToInt(RequestDocumentEntity::getPosition)
                        .max()
                        .orElse(-1)
                + 1;
        RequestDocumentEntity d = new RequestDocumentEntity(UUID.randomUUID(), r, position, now);
        d.requestedByNotary(body.description(), mime);
        r.getDocuments().add(d);
        r.touch(now);
        requests.flush();
        return initialise(r);
    }

    @Transactional
    public OnboardingRequestEntity upload(UUID id, Caller caller, Dtos.UploadInput body) {
        if (body == null || body.id() == null) {
            throw ApiException.badRequest("The document id is required");
        }
        if (body.filename() == null
                || body.filename().isBlank()
                || body.filename().length() > 255) {
            throw ApiException.badRequest("filename is required (1 to 255 characters)");
        }
        if (body.content() == null || body.content().isBlank()) {
            throw ApiException.badRequest("The document content is required");
        }
        byte[] content;
        try {
            content = Base64.getDecoder().decode(body.content().replaceAll("\\s", ""));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("The document content is not valid base64");
        }
        if (content.length == 0) {
            throw ApiException.badRequest("The document content is empty");
        }
        if (content.length > properties.maxDocumentBytes()) {
            throw ApiException.payloadTooLarge(
                    "The document is larger than " + properties.maxDocumentBytes() + " bytes");
        }
        OnboardingRequestEntity r = access(id, caller);
        RequestDocumentEntity d = r.getDocuments().stream()
                .filter(x -> x.getId().equals(body.id()))
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("Unknown document id for this onboarding request"));
        if (r.getStatus() != RequestStatus.IN_PROGRESS) {
            throw ApiException.invalidState();
        }
        if (d.getType() == DocumentType.EIDAS) {
            throw ApiException.badRequest("A document of type eIDAS is filled by the eIDAS attribute fetch");
        }
        if (!signatureMatches(d.getMimeTypeValue(), content)) {
            throw ApiException.badRequest("The document content does not match the mime type " + d.getMimeTypeValue());
        }
        Instant now = clock.instant();
        d.storeContent(body.filename().trim(), content, now);
        resetExecutions(r, d.getId());
        r.touch(now);
        requests.flush();
        return initialise(r);
    }

    static boolean signatureMatches(String mime, byte[] c) {
        return ContentTypeCheck.matches(mime, c);
    }

    private static void resetExecutions(OnboardingRequestEntity r, UUID documentId) {
        for (RuleSnapshotEntity s : r.getRuleSnapshots()) {
            if (s.references(documentId) && s.getExecution() != null) {
                s.getExecution().reset();
            }
        }
    }

    @Transactional
    public void deleteDocument(UUID id, UUID documentId, Caller caller) {
        OnboardingRequestEntity r = access(id, caller);
        RequestDocumentEntity d = document(r, documentId);
        if (r.getStatus() != RequestStatus.IN_PROGRESS) {
            throw ApiException.invalidState();
        }
        Instant now = clock.instant();
        d.clearContent(now);
        resetExecutions(r, documentId);
        r.touch(now);
    }

    @Transactional(readOnly = true)
    public RequestDocumentEntity getDocument(UUID id, UUID documentId, Caller caller) {
        OnboardingRequestEntity r = initialise(access(id, caller));
        return document(r, documentId);
    }

    // ----- eIDAS (D10, D18, D24, D53, SIMPL-20249, SIMPL-20637) -----

    @Transactional
    public void fetchEidas(UUID id, UUID documentId, Caller caller) {
        OnboardingRequestEntity r = access(id, caller);
        RequestDocumentEntity d = document(r, documentId);
        if (!properties.eidasEnabled()) {
            throw ApiException.forbidden(TemplateService.EIDAS_DISABLED);
        }
        if (d.getType() != DocumentType.EIDAS) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, ONLY_EIDAS_TYPE, true);
        }
        if (r.getStatus() != RequestStatus.IN_PROGRESS) {
            throw ApiException.invalidState();
        }
        if (!caller.eidas()) {
            throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, ONLY_EIDAS_LOGIN, true);
        }
        byte[] raw = eidasDocument(caller);
        if (eidasParser.readDocument(raw).isEmpty()) {
            throw ApiException.unavailable("The eIDAS authentication provider gave no valid eIDAS document");
        }
        Instant now = clock.instant();
        d.storeContent("eidas-attributes.json", raw, now);
        resetExecutions(r, documentId);
        r.touch(now);
    }

    private byte[] eidasDocument(Caller caller) {
        Object claim = caller.claims().get("smssp_response");
        if (claim != null) {
            return mapper.writeValueAsBytes(Map.of("smssp_response", claim));
        }
        return eidasClient.fetch(caller.bearerToken());
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> eidasValues(UUID id, UUID documentId, Caller caller) {
        OnboardingRequestEntity r = access(id, caller);
        RequestDocumentEntity d = document(r, documentId);
        if (!properties.eidasEnabled()) {
            throw ApiException.forbidden(TemplateService.EIDAS_DISABLED);
        }
        if (d.getType() != DocumentType.EIDAS) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, ONLY_EIDAS_TYPE, true);
        }
        if (!d.hasContent()) {
            return Map.of();
        }
        return eidasParser.values(d.getContent());
    }

    // ----- identity attributes (D17 as settled) -----

    @Transactional(readOnly = true)
    public List<String> identityAttributes(UUID id, Caller caller) {
        return List.copyOf(access(id, caller).getIdentityAttributes());
    }

    @Transactional
    public void replaceIdentityAttributes(UUID id, Caller caller, List<Dtos.IdentityAttribute> body) {
        if (body == null) {
            throw ApiException.badRequest("The request body is required");
        }
        List<String> codes = TemplateService.codes(body);
        OnboardingRequestEntity r = access(id, caller);
        if (FINAL.contains(r.getStatus())) {
            throw ApiException.invalidState();
        }
        if (!codes.isEmpty()) {
            Set<String> known = sap.enabledCodes(caller.bearerToken());
            List<String> unknown =
                    codes.stream().filter(c -> !known.contains(c)).toList();
            if (!unknown.isEmpty()) {
                throw ApiException.badRequest("Unknown identity attribute code(s): " + String.join(", ", unknown));
            }
        }
        r.replaceIdentityAttributes(codes);
        r.touch(clock.instant());
    }

    // ----- delete (D13) -----

    @Transactional
    public void delete(UUID id, Caller caller) {
        if (caller.isNotary()) {
            OnboardingRequestEntity r = access(id, caller);
            if (!FINAL.contains(r.getStatus())) {
                throw ApiException.invalidState();
            }
            remove(r, new BusinessLog.Actor(caller.subject()));
        } else if (caller.isApplicant()) {
            OnboardingRequestEntity r = access(id, caller);
            if (FINAL.contains(r.getStatus())) {
                throw ApiException.invalidState();
            }
            remove(r, new BusinessLog.Actor(caller.subject()));
        } else {
            throw ApiException.forbidden("Access denied");
        }
    }

    public void remove(OnboardingRequestEntity r, BusinessLog.Actor actor) {
        businessLog.deleted(r, actor);
        requests.delete(r);
        requests.flush();
    }

    // ----- user data -----

    @Transactional(readOnly = true)
    public Optional<OnboardingRequestEntity> latest(Caller caller) {
        return requests.findByApplicantId(caller.subject()).stream()
                .max(Comparator.comparing(OnboardingRequestEntity::getCreationTimestamp));
    }

    public static boolean hasFaults(OnboardingRequestEntity r) {
        return r.getRuleSnapshots().stream()
                .anyMatch(s -> s.getExecution() != null && s.getExecution().getStatus() == ExecutionStatus.FAULT);
    }
}
