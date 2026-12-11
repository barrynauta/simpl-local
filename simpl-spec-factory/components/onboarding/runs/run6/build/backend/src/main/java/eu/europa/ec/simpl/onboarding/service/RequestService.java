package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.DocumentDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.EidasAttributeWithValueDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.IdentityAttributeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.PageMetadata;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RequestDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RequestPageDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.UserOnboardingDataDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.UserSessionDataDto;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.AdditionalDocumentBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.CommentBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.CreateRequestBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.IdentityAttributeBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.RejectBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.UpdateRequestBody;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.UploadBody;
import eu.europa.ec.simpl.onboarding.client.EidasClient;
import eu.europa.ec.simpl.onboarding.client.SecurityAttributesClient;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.AccountDeletionEntity;
import eu.europa.ec.simpl.onboarding.domain.CommentEntity;
import eu.europa.ec.simpl.onboarding.domain.DocumentTemplateEntity;
import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.MimeTypeEntity;
import eu.europa.ec.simpl.onboarding.domain.ParticipantTypeEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestDocumentEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestRuleEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.domain.RuleEntity;
import eu.europa.ec.simpl.onboarding.domain.TemplateEntity;
import eu.europa.ec.simpl.onboarding.error.ApiException;
import eu.europa.ec.simpl.onboarding.error.Messages;
import eu.europa.ec.simpl.onboarding.error.ProblemType;
import eu.europa.ec.simpl.onboarding.repo.AccountDeletionRepository;
import eu.europa.ec.simpl.onboarding.repo.DocumentContentStore;
import eu.europa.ec.simpl.onboarding.repo.MimeTypeRepository;
import eu.europa.ec.simpl.onboarding.repo.RequestRepository;
import eu.europa.ec.simpl.onboarding.repo.RuleRepository;
import eu.europa.ec.simpl.onboarding.repo.TemplateRepository;
import eu.europa.ec.simpl.onboarding.security.Caller;
import eu.europa.ec.simpl.onboarding.service.BusinessLog.Actor;
import eu.europa.ec.simpl.onboarding.util.Base58;
import eu.europa.ec.simpl.onboarding.util.Check;
import eu.europa.ec.simpl.onboarding.util.MimeCheck;
import eu.europa.ec.simpl.onboarding.util.Paging;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The onboarding request and everything an applicant or a NOTARY does with it (D5 to D18, D34, D53, D54). */
@Service
public class RequestService {

    static final Set<RequestStatus> OPEN =
            EnumSet.of(RequestStatus.IN_PROGRESS, RequestStatus.EVALUATING, RequestStatus.IN_REVIEW);
    private static final Map<String, String> SORT = Map.ofEntries(
            Map.entry("id", "id"),
            Map.entry("creationTimestamp", "createdAt"),
            Map.entry("updateTimestamp", "updatedAt"),
            Map.entry("lastStatusUpdateTimestamp", "lastStatusUpdateAt"),
            Map.entry("organization", "organization"),
            Map.entry("contactEmail", "contactEmail"),
            Map.entry("status", "status"),
            Map.entry("expirationTimeframe", "expirationTimeframe"),
            Map.entry("email", "applicantEmail"),
            Map.entry("applicant.email", "applicantEmail"),
            Map.entry("participantType", "participantTypeId"));

    private final RequestRepository requests;
    private final TemplateRepository templates;
    private final RuleRepository rules;
    private final MimeTypeRepository mimeTypes;
    private final AccountDeletionRepository deletions;
    private final DocumentContentStore contents;
    private final ParticipantTypes participantTypes;
    private final Mapper mapper;
    private final Lifecycle lifecycle;
    private final BusinessLog log;
    private final EvaluationService evaluation;
    private final Approval approval;
    private final SecurityAttributesClient sap;
    private final EidasClient eidasClient;
    private final EidasDocuments eidasDocuments;
    private final MimeCheck mimeCheck;
    private final OnboardingProperties props;

    public RequestService(
            RequestRepository requests,
            TemplateRepository templates,
            RuleRepository rules,
            MimeTypeRepository mimeTypes,
            AccountDeletionRepository deletions,
            DocumentContentStore contents,
            ParticipantTypes participantTypes,
            Mapper mapper,
            Lifecycle lifecycle,
            BusinessLog log,
            EvaluationService evaluation,
            Approval approval,
            SecurityAttributesClient sap,
            EidasClient eidasClient,
            EidasDocuments eidasDocuments,
            MimeCheck mimeCheck,
            OnboardingProperties props) {
        this.requests = requests;
        this.templates = templates;
        this.rules = rules;
        this.mimeTypes = mimeTypes;
        this.deletions = deletions;
        this.contents = contents;
        this.participantTypes = participantTypes;
        this.mapper = mapper;
        this.lifecycle = lifecycle;
        this.log = log;
        this.evaluation = evaluation;
        this.approval = approval;
        this.sap = sap;
        this.eidasClient = eidasClient;
        this.eidasDocuments = eidasDocuments;
        this.mimeCheck = mimeCheck;
        this.props = props;
    }

    private static Actor actor(Caller c) {
        return new Actor(c.actorName());
    }

    /** Loads a request the caller may reach: a NOTARY every one, anyone else only their own (D6). */
    RequestEntity load(Caller caller, UUID id) {
        RequestEntity r = requests.findById(id).orElseThrow(RequestService::notFound);
        if (!caller.isNotary() && !r.applicantSub.equals(caller.sub())) {
            throw notFound();
        }
        return r;
    }

    /** Loads a request only its owner may change. */
    RequestEntity loadOwn(Caller caller, UUID id) {
        RequestEntity r = requests.findById(id).orElseThrow(RequestService::notFound);
        if (!r.applicantSub.equals(caller.sub())) {
            throw notFound();
        }
        return r;
    }

    static ApiException notFound() {
        return ApiException.notFound("Onboarding request");
    }

    private static boolean isOwner(Caller c, RequestEntity r) {
        return r.applicantSub.equals(c.sub());
    }

    // ---------- create (D14) ----------

    @Transactional
    public RequestDto create(Caller caller, CreateRequestBody body) {
        Check.present(body, "body");
        String organization =
                Check.text(body.organization(), "organization", 255).trim();
        String contactEmail = Check.email(body.contactEmail(), "contactEmail");
        TemplateEntity t = resolveTemplate(body);
        if (requests.existsForApplicantAndOrganization(caller.sub(), organization)) {
            throw ApiException.conflict(Messages.DUPLICATE_ORGANISATION);
        }
        Instant now = lifecycle.now();
        RequestEntity r = new RequestEntity();
        r.id = UUID.randomUUID();
        r.status = RequestStatus.IN_PROGRESS;
        r.participantTypeId = t.participantTypeId;
        r.templateId = t.id;
        r.organization = organization;
        r.contactEmail = contactEmail;
        r.applicantSub = caller.sub();
        r.applicantUsername = caller.username();
        r.applicantFirstName = caller.firstName();
        r.applicantLastName = caller.lastName();
        r.applicantEmail = caller.email();
        r.applicantRealm = caller.realm();
        r.authProvider = caller.authProvider();
        r.expirationTimeframe = t.expirationTimeframe;
        r.expirationUnit = t.expirationUnit;
        r.createdAt = now;
        r.updatedAt = now;
        r.lastStatusUpdateAt = now;
        r.identityAttributes.addAll(t.identityAttributes);
        Map<UUID, UUID> docByTemplate = new HashMap<>();
        int pos = 0;
        for (DocumentTemplateEntity dt : t.documents) {
            RequestDocumentEntity d = new RequestDocumentEntity();
            d.id = UUID.randomUUID();
            d.position = pos++;
            d.documentTemplateId = dt.id;
            d.templateName = dt.name;
            d.templateDescription = dt.description;
            d.description = dt.description;
            d.mandatory = dt.mandatory;
            d.type = dt.type;
            d.mimeTypeId = dt.mimeTypeId;
            MimeTypeEntity m = mimeTypes.findById(dt.mimeTypeId).orElse(null);
            d.mimeValue = m == null ? null : m.value;
            d.mimeDescription = m == null ? null : m.description;
            d.createdAt = now;
            d.updatedAt = now;
            r.documents.add(d);
            docByTemplate.put(dt.id, d.id);
        }
        int rulePos = 0;
        for (RuleEntity rule : rules.findTopLevel(t.id)) {
            if (rule.isEffectiveAt(now)) {
                RequestRuleEntity copy = copy(rule, docByTemplate, rulePos++);
                r.rules.add(copy);
            }
        }
        requests.save(r);
        log.created(actor(caller), r);
        return mapper.request(r);
    }

    private TemplateEntity resolveTemplate(CreateRequestBody body) {
        if (body.onboardingProcedureTemplate() != null
                && body.onboardingProcedureTemplate().id() != null) {
            return templates
                    .findById(body.onboardingProcedureTemplate().id())
                    .orElseThrow(() -> ApiException.badRequest("Unknown onboarding procedure template"));
        }
        if (body.participantType() == null
                || (body.participantType().id() == null
                        && body.participantType().value() == null)) {
            throw ApiException.badRequest("participantType or onboardingProcedureTemplate is required");
        }
        ParticipantTypeEntity type = body.participantType().id() != null
                ? participantTypes.byId(body.participantType().id()).orElse(null)
                : participantTypes.byValue(body.participantType().value()).orElse(null);
        if (type == null) {
            throw ApiException.badRequest("Unknown participant type");
        }
        return templates
                .findByParticipantTypeId(type.id)
                .orElseThrow(() ->
                        ApiException.badRequest("No onboarding procedure template exists for this participant type"));
    }

    private static RequestRuleEntity copy(RuleEntity src, Map<UUID, UUID> docByTemplate, int pos) {
        RequestRuleEntity c = new RequestRuleEntity();
        c.id = UUID.randomUUID();
        c.position = pos;
        c.sourceRuleId = src.id;
        c.ruleType = src.ruleType;
        c.name = src.name;
        c.description = src.description;
        c.forApproval = src.forApproval;
        c.required = src.required;
        c.documentId = src.documentTemplateId == null ? null : docByTemplate.get(src.documentTemplateId);
        c.validationUri = src.validationUri;
        c.strategy = src.strategy;
        c.eidasPersonType = src.eidasPersonType;
        c.eidasAttributeId = src.eidasAttributeId;
        c.eidasCondition = src.eidasCondition;
        c.eidasValue = src.eidasValue;
        c.status = ExecutionStatus.NOT_EXECUTED;
        int p = 0;
        for (RuleEntity child : src.children) {
            c.children.add(copy(child, docByTemplate, p++));
        }
        return c;
    }

    // ---------- read ----------

    @Transactional(readOnly = true)
    public RequestDto get(Caller caller, UUID id) {
        return mapper.request(load(caller, id));
    }

    @Transactional(readOnly = true)
    public RequestPageDto search(Caller caller, Integer page, Integer size, String[] sort, Map<String, String> filter) {
        var pr = Paging.of(page, size, sort, SORT, Sort.by("createdAt"), props.maxPageSize());
        Specification<RequestEntity> spec = filter(caller, filter);
        Page<RequestEntity> p = requests.findAll(spec, pr);
        List<RequestDto> content = p.getContent().stream().map(mapper::request).toList();
        return new RequestPageDto(
                content,
                new PageMetadata(pr.getPageSize(), pr.getPageNumber(), p.getTotalElements(), p.getTotalPages()),
                content.isEmpty());
    }

    private Specification<RequestEntity> filter(Caller caller, Map<String, String> f) {
        String email = f.get("email");
        String organization = f.get("organization");
        String status = f.get("status");
        RequestStatus st = null;
        if (status != null && !status.isBlank()) {
            try {
                st = RequestStatus.valueOf(status.trim());
            } catch (IllegalArgumentException e) {
                throw ApiException.badRequest("Invalid status filter");
            }
        }
        Instant cFrom = time(f, "creationTimestampFrom");
        Instant cTo = time(f, "creationTimestampTo");
        Instant uFrom = time(f, "updateTimestampFrom");
        Instant uTo = time(f, "updateTimestampTo");
        Instant sFrom = time(f, "lastStatusUpdateTimestampFrom");
        Instant sTo = time(f, "lastStatusUpdateTimestampTo");
        RequestStatus statusFilter = st;
        boolean all = caller.isNotary();
        return (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (!all) {
                ps.add(cb.equal(root.get("applicantSub"), caller.sub()));
            }
            if (email != null && !email.isBlank()) {
                ps.add(cb.equal(
                        cb.lower(root.get("applicantEmail")), email.trim().toLowerCase(Locale.ROOT)));
            }
            if (organization != null && !organization.isBlank()) {
                ps.add(cb.like(
                        cb.lower(root.get("organization")),
                        "%" + escapeLike(organization.trim().toLowerCase(Locale.ROOT)) + "%",
                        '\\'));
            }
            if (statusFilter != null) {
                ps.add(cb.equal(root.get("status"), statusFilter));
            }
            range(ps, cb, root.get("createdAt"), cFrom, cTo);
            range(ps, cb, root.get("updatedAt"), uFrom, uTo);
            range(ps, cb, root.get("lastStatusUpdateAt"), sFrom, sTo);
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }

    private static void range(
            List<Predicate> ps,
            jakarta.persistence.criteria.CriteriaBuilder cb,
            jakarta.persistence.criteria.Path<Instant> path,
            Instant from,
            Instant to) {
        if (from != null) {
            ps.add(cb.greaterThanOrEqualTo(path, from));
        }
        if (to != null) {
            ps.add(cb.lessThanOrEqualTo(path, to));
        }
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    static Instant time(Map<String, String> f, String name) {
        String v = f.get(name);
        if (v == null || v.isBlank()) {
            return null;
        }
        String s = v.trim().replace(' ', 'T');
        try {
            return OffsetDateTime.parse(s, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                    .toInstant();
        } catch (DateTimeParseException e) {
            try {
                return Instant.parse(s);
            } catch (DateTimeParseException e2) {
                try {
                    return OffsetDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss[.SSS]XXX"))
                            .toInstant();
                } catch (DateTimeParseException e3) {
                    throw ApiException.badRequest("Invalid date-time in " + name);
                }
            }
        }
    }

    // ---------- update (D12, D18, REG-011) ----------

    @Transactional
    public RequestDto update(Caller caller, UUID id, UpdateRequestBody body) {
        Check.present(body, "body");
        boolean timeframe = body.expirationTimeframe() != null || body.expirationTimeframeTimeUnit() != null;
        if (!timeframe && body.credentialId() == null) {
            throw ApiException.badRequest(
                    "At least one of expirationTimeframe, expirationTimeframeTimeUnit or credentialId is required");
        }
        if (timeframe && !caller.isNotary()) {
            throw ApiException.badRequest("Only a NOTARY can change the expiration timeframe");
        }
        if (body.expirationTimeframe() != null) {
            Check.timeframe(body.expirationTimeframe(), "expirationTimeframe");
        }
        if (body.credentialId() != null && !Base58.isCredentialId(body.credentialId())) {
            throw ApiException.badRequest("credentialId must be a base58btc encoded 48-byte digest");
        }
        RequestEntity r = load(caller, id);
        if (body.expirationTimeframe() != null) {
            r.expirationTimeframe = body.expirationTimeframe();
        }
        if (body.expirationTimeframeTimeUnit() != null) {
            r.expirationUnit = body.expirationTimeframeTimeUnit();
        }
        if (body.credentialId() != null) {
            r.credentialId = body.credentialId();
        }
        r.updatedAt = lifecycle.now();
        requests.saveAndFlush(r);
        return mapper.request(r);
    }

    // ---------- delete (D13) ----------

    @Transactional
    public void delete(Caller caller, UUID id) {
        if (!caller.isApplicant() && !caller.isNotary()) {
            throw ApiException.forbidden(Messages.NO_ROLES);
        }
        RequestEntity r = requests.findById(id).orElseThrow(RequestService::notFound);
        boolean own = isOwner(caller, r);
        if (caller.isApplicant() && own) {
            if (!OPEN.contains(r.status)) {
                throw cannotDelete(r);
            }
        } else if (caller.isNotary()) {
            if (!r.status.isFinal()) {
                throw cannotDelete(r);
            }
        } else {
            throw notFound();
        }
        log.deleted(actor(caller), r);
        requests.delete(r);
    }

    private static ApiException cannotDelete(RequestEntity r) {
        return ApiException.conflict("Cannot delete onboarding request " + r.id + " in status " + r.status.name());
    }

    // ---------- comments (D10, D77) ----------

    @Transactional
    public RequestDto addComment(Caller caller, UUID id, CommentBody body) {
        Check.present(body, "body");
        String content = Check.text(body.content(), "content", 5000);
        RequestEntity r = load(caller, id);
        boolean allowed = (isOwner(caller, r) && r.status == RequestStatus.IN_PROGRESS)
                || (caller.isNotary() && r.status == RequestStatus.IN_REVIEW);
        if (!allowed) {
            throw ApiException.invalidState();
        }
        Instant now = lifecycle.now();
        CommentEntity c = new CommentEntity();
        c.id = UUID.randomUUID();
        c.author = caller.actorName();
        c.content = content;
        c.createdAt = now;
        c.updatedAt = now;
        r.comments.add(c);
        r.updatedAt = now;
        requests.saveAndFlush(r);
        return mapper.request(r);
    }

    // ---------- documents (D10, D11, D54) ----------

    @Transactional
    public RequestDto upload(Caller caller, UUID id, UploadBody body) {
        Check.present(body, "body");
        Check.present(body.id(), "id");
        String filename = Check.text(body.filename(), "filename", 255);
        byte[] content = decode(Check.present(body.content(), "content"));
        if (content.length == 0) {
            throw ApiException.badRequest("content must not be empty");
        }
        if (content.length > props.maxDocumentBytes()) {
            throw new ApiException(
                    ProblemType.PAYLOAD_TOO_LARGE,
                    "Payload Too Large",
                    "The document is larger than " + props.maxDocumentBytes() + " bytes");
        }
        RequestEntity r = loadOwn(caller, id);
        if (r.status != RequestStatus.IN_PROGRESS) {
            throw ApiException.invalidState();
        }
        RequestDocumentEntity d = r.document(body.id());
        if (d == null) {
            throw ApiException.badRequest("Unknown document id for this onboarding request");
        }
        if (d.type == DocumentType.EIDAS) {
            throw ApiException.badRequest("A document of type eIDAS is filled by retrieving the eIDAS attributes");
        }
        if (!mimeCheck.matches(content, filename, d.mimeValue)) {
            throw ApiException.badRequest(Messages.CONTENT_MISMATCH);
        }
        Instant now = lifecycle.now();
        d.filename = filename;
        d.filesize = (long) content.length;
        d.contentVersion++;
        d.updatedAt = now;
        r.updatedAt = now;
        resetExecutions(r, d.id);
        requests.saveAndFlush(r);
        contents.write(d.id, content);
        return mapper.request(r);
    }

    private static byte[] decode(String base64) {
        try {
            return Base64.getMimeDecoder().decode(base64.trim());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("content must be valid base64");
        }
    }

    /** A content change makes the rules that read the document run again (D8). */
    static void resetExecutions(RequestEntity r, UUID documentId) {
        for (RequestRuleEntity rule : r.rules) {
            if (Mapper.documentsOf(rule).contains(documentId)) {
                rule.status = ExecutionStatus.NOT_EXECUTED;
                rule.remarks = null;
                rule.executionStart = null;
                rule.executionEnd = null;
            }
        }
    }

    @Transactional
    public void deleteDocument(Caller caller, UUID id, UUID documentId) {
        RequestEntity r = loadOwn(caller, id);
        if (r.status != RequestStatus.IN_PROGRESS) {
            throw ApiException.invalidState();
        }
        RequestDocumentEntity d = r.document(documentId);
        if (d == null) {
            throw ApiException.notFound("Document");
        }
        Instant now = lifecycle.now();
        d.filename = null;
        d.filesize = null;
        d.contentVersion++;
        d.updatedAt = now;
        r.updatedAt = now;
        resetExecutions(r, d.id);
        requests.saveAndFlush(r);
        contents.write(d.id, null);
    }

    @Transactional(readOnly = true)
    public DocumentDto document(Caller caller, UUID id, UUID documentId) {
        RequestEntity r = load(caller, id);
        RequestDocumentEntity d = r.document(documentId);
        if (d == null) {
            throw ApiException.notFound("Document");
        }
        byte[] content = d.hasContent() ? contents.read(d.id) : null;
        return mapper.document(r, d, content);
    }

    @Transactional
    public RequestDto requestAdditionalDocument(Caller caller, UUID id, AdditionalDocumentBody body) {
        Check.present(body, "body");
        String description = Check.text(body.description(), "description", 255);
        if (body.mimeType() == null
                || (body.mimeType().id() == null && body.mimeType().value() == null)) {
            throw ApiException.badRequest("mimeType is required");
        }
        MimeTypeEntity mime = body.mimeType().id() != null
                ? mimeTypes.findById(body.mimeType().id()).orElse(null)
                : mimeTypes.findAll().stream()
                        .filter(m -> m.value.equals(body.mimeType().value()))
                        .findFirst()
                        .orElse(null);
        if (mime == null) {
            throw ApiException.badRequest("Unknown mime type");
        }
        RequestEntity r = load(caller, id);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.invalidState();
        }
        Instant now = lifecycle.now();
        RequestDocumentEntity d = new RequestDocumentEntity();
        d.id = UUID.randomUUID();
        d.position = r.documents.stream().mapToInt(x -> x.position + 1).max().orElse(0);
        d.description = description;
        d.mandatory = true;
        d.type = DocumentType.UPLOAD;
        d.mimeTypeId = mime.id;
        d.mimeValue = mime.value;
        d.mimeDescription = mime.description;
        d.requestedByNotary = true;
        d.createdAt = now;
        d.updatedAt = now;
        r.documents.add(d);
        r.updatedAt = now;
        requests.saveAndFlush(r);
        return mapper.request(r);
    }

    // ---------- identity attributes (D17) ----------

    @Transactional(readOnly = true)
    public List<IdentityAttributeDto> identityAttributes(Caller caller, UUID id) {
        return load(caller, id).identityAttributes.stream()
                .map(IdentityAttributeDto::new)
                .toList();
    }

    @Transactional
    public void setIdentityAttributes(Caller caller, UUID id, List<IdentityAttributeBody> body) {
        List<String> codes = TemplateService.codes(Check.present(body, "body"));
        RequestEntity r = load(caller, id);
        if (r.status.isFinal()) {
            throw ApiException.invalidState();
        }
        List<String> unknown = new ArrayList<>();
        for (String code : codes) {
            if (!sap.isKnownCode(code)) {
                unknown.add(code);
            }
        }
        if (!unknown.isEmpty()) {
            throw ApiException.badRequest("The following Identity Attributes codes are not valid for this dataspace: "
                    + String.join(", ", unknown));
        }
        r.identityAttributes.clear();
        r.identityAttributes.addAll(codes);
        r.updatedAt = lifecycle.now();
        requests.saveAndFlush(r);
    }

    // ---------- eIDAS (D10, D24, D53) ----------

    @Transactional
    public void fetchEidas(Caller caller, UUID id, UUID documentId) {
        RequestEntity r = loadOwn(caller, id);
        if (r.status != RequestStatus.IN_PROGRESS) {
            throw ApiException.invalidState();
        }
        RequestDocumentEntity d = r.document(documentId);
        if (d == null) {
            throw ApiException.notFound("Document");
        }
        if (d.type != DocumentType.EIDAS) {
            throw ApiException.badRequest(Messages.FETCH_ONLY_ON_EIDAS);
        }
        if (!caller.isEidasLogin()) {
            throw ApiException.conflict(Messages.EIDAS_LOGIN_REQUIRED);
        }
        List<EidasAttributeWithValueDto> attributes = eidasDocuments.match(eidasClient.fetch(caller.token()));
        byte[] content = eidasDocuments.toContent(attributes);
        Instant now = lifecycle.now();
        d.filename = "eidas-attributes.json";
        d.filesize = (long) content.length;
        d.contentVersion++;
        d.updatedAt = now;
        r.updatedAt = now;
        resetExecutions(r, d.id);
        requests.saveAndFlush(r);
        contents.write(d.id, content);
    }

    @Transactional(readOnly = true)
    public List<EidasAttributeWithValueDto> eidasAttributes(Caller caller, UUID id, UUID documentId) {
        RequestEntity r = load(caller, id);
        RequestDocumentEntity d = r.document(documentId);
        if (d == null) {
            throw ApiException.notFound("Document");
        }
        if (d.type != DocumentType.EIDAS) {
            throw ApiException.badRequest(Messages.ATTRIBUTES_ONLY_ON_EIDAS);
        }
        if (!d.hasContent()) {
            return List.of();
        }
        return eidasDocuments.fromContent(contents.read(d.id));
    }

    // ---------- status moves (D7, D8, D9, D17) ----------

    @Transactional
    public RequestDto submit(Caller caller, UUID id) {
        RequestEntity r = loadOwn(caller, id);
        if (r.status != RequestStatus.IN_PROGRESS) {
            throw ApiException.operationNotPermitted();
        }
        boolean missing = r.documents.stream().anyMatch(d -> d.mandatory && !d.hasContent());
        if (missing) {
            throw ApiException.badRequest(Messages.MISSING_MANDATORY_DOCUMENTS);
        }
        List<RequestRuleEntity> toRun = r.rules.stream()
                .filter(x -> x.status == ExecutionStatus.NOT_EXECUTED
                        || x.status == ExecutionStatus.FAULT
                        || x.status == ExecutionStatus.IN_PROGRESS)
                .toList();
        evaluation.start(r, toRun, actor(caller));
        requests.saveAndFlush(r);
        return mapper.request(r);
    }

    @Transactional
    public RequestDto approve(Caller caller, UUID id) {
        RequestEntity r = load(caller, id);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.operationNotPermitted();
        }
        approval.provision(r);
        lifecycle.move(r, RequestStatus.APPROVED, actor(caller));
        requests.saveAndFlush(r);
        return mapper.request(r);
    }

    @Transactional
    public RequestDto reject(Caller caller, UUID id, RejectBody body) {
        Check.present(body, "body");
        String cause = Check.text(body.rejectionCause(), "rejectionCause", 255);
        RequestEntity r = load(caller, id);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.operationNotPermitted();
        }
        r.rejectionCause = cause;
        lifecycle.move(r, RequestStatus.REJECTED, actor(caller));
        r.rejectionCause = cause;
        requests.saveAndFlush(r);
        return mapper.request(r);
    }

    @Transactional
    public RequestDto requestRevision(Caller caller, UUID id) {
        RequestEntity r = load(caller, id);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.operationNotPermitted();
        }
        lifecycle.move(r, RequestStatus.IN_PROGRESS, actor(caller));
        requests.saveAndFlush(r);
        return mapper.request(r);
    }

    @Transactional
    public void evaluateFaultRules(Caller caller, UUID id) {
        RequestEntity r = load(caller, id);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.operationNotPermitted();
        }
        List<RequestRuleEntity> faults =
                r.rules.stream().filter(x -> x.status == ExecutionStatus.FAULT).toList();
        if (faults.isEmpty()) {
            throw ApiException.badRequest(Messages.NO_FAULT_EXECUTIONS);
        }
        evaluation.start(r, faults, actor(caller));
        requests.saveAndFlush(r);
    }

    // ---------- user ----------

    public UserSessionDataDto session(Caller caller) {
        return new UserSessionDataDto(
                caller.username(),
                caller.firstName(),
                caller.lastName(),
                caller.email(),
                caller.authProvider(),
                caller.roles().stream().sorted().toList());
    }

    @Transactional(readOnly = true)
    public UserOnboardingDataDto onboardingData(Caller caller) {
        String organization = requests.findByApplicantSubOrderByCreatedAtDesc(caller.sub()).stream()
                .findFirst()
                .map(r -> r.organization)
                .orElse(null);
        return new UserOnboardingDataDto(
                caller.username(), caller.firstName(), caller.lastName(), caller.email(), organization);
    }

    /** Marks the caller's account for deletion; the account deletion job does the rest (D13). */
    @Transactional
    public void deleteUser(Caller caller) {
        if (deletions.existsById(caller.sub())) {
            return;
        }
        AccountDeletionEntity a = new AccountDeletionEntity();
        a.sub = caller.sub();
        a.username = caller.username();
        a.realm = caller.realm();
        a.requestedAt = lifecycle.now();
        deletions.save(a);
    }
}
