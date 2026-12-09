package eu.simpl.onboarding.service;

import eu.simpl.onboarding.client.Clients;
import eu.simpl.onboarding.domain.DocumentContent;
import eu.simpl.onboarding.domain.DocumentContentRepository;
import eu.simpl.onboarding.domain.DocumentTemplate;
import eu.simpl.onboarding.domain.DocumentTemplateRepository;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.EidasDocument;
import eu.simpl.onboarding.domain.EidasDocumentRepository;
import eu.simpl.onboarding.domain.ExecutionStatus;
import eu.simpl.onboarding.domain.MimeType;
import eu.simpl.onboarding.domain.MimeTypeRepository;
import eu.simpl.onboarding.domain.OnboardingRequest;
import eu.simpl.onboarding.domain.OnboardingRequestRepository;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.ParticipantTypeRepository;
import eu.simpl.onboarding.domain.RequestComment;
import eu.simpl.onboarding.domain.RequestCommentRepository;
import eu.simpl.onboarding.domain.RequestDocument;
import eu.simpl.onboarding.domain.RequestDocumentRepository;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.domain.RuleExecution;
import eu.simpl.onboarding.domain.RuleExecutionRepository;
import eu.simpl.onboarding.domain.Template;
import eu.simpl.onboarding.domain.TemplateRepository;
import eu.simpl.onboarding.domain.TimeUnitValue;
import eu.simpl.onboarding.domain.ValidationRuleEntity;
import eu.simpl.onboarding.domain.ValidationRuleRepository;
import eu.simpl.onboarding.error.ApiException;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.Dtos.AdditionalDocumentInput;
import eu.simpl.onboarding.web.Dtos.CommentInput;
import eu.simpl.onboarding.web.Dtos.CreateRequestInput;
import eu.simpl.onboarding.web.Dtos.DocumentDto;
import eu.simpl.onboarding.web.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.web.Dtos.IdentityAttributeInput;
import eu.simpl.onboarding.web.Dtos.PageMeta;
import eu.simpl.onboarding.web.Dtos.Ref;
import eu.simpl.onboarding.web.Dtos.RejectInput;
import eu.simpl.onboarding.web.Dtos.RequestDto;
import eu.simpl.onboarding.web.Dtos.RequestPage;
import eu.simpl.onboarding.web.Dtos.UpdateRequestInput;
import eu.simpl.onboarding.web.Dtos.UploadInput;
import eu.simpl.onboarding.web.Dtos.UserOnboardingDataDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Onboarding requests: creation, search, documents, comments, decisions and deletion (D6 to D18). */
@Service
public class RequestService {

    public static final String NOT_PERMITTED = "Operation not permitted";
    static final String NOT_FOUND = "Onboarding request not found";
    static final String EIDAS_ONLY_READ = "eIDAS attributes are available only on documents of type eIDAS";
    static final String EIDAS_ONLY_FETCH = "This operation is allowed only on a document of type eIDAS";
    static final String EIDAS_LOGIN_ONLY = "Only users authenticated via eIDAS can upload this document";
    static final String DUPLICATE_ORG =
            "It is not possible to create multiple onboarding requests with the same organisation name";
    static final String EXPIRED_CAUSE = "Closed due to inactivity";

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "id", "id", "creationTimestamp", "createdAt", "updateTimestamp", "updatedAt",
            "lastStatusUpdateTimestamp", "lastStatusUpdateAt", "organization", "organization", "status", "status",
            "contactEmail", "contactEmail", "expirationTimeframe", "expirationTimeframe");

    private final OnboardingRequestRepository requests;
    private final RequestDocumentRepository documents;
    private final DocumentContentRepository contents;
    private final EidasDocumentRepository eidasDocuments;
    private final RuleExecutionRepository executions;
    private final RequestCommentRepository comments;
    private final TemplateRepository templates;
    private final DocumentTemplateRepository documentTemplates;
    private final ValidationRuleRepository rules;
    private final ParticipantTypeRepository participantTypes;
    private final MimeTypeRepository mimeTypes;
    private final ReferenceService reference;
    private final EvaluationService evaluation;
    private final Clients clients;
    private final Mails mails;
    private final BusinessLog businessLog;
    private final Mapper mapper;
    private final JsonMapper json;
    private final EntityManager em;
    private final eu.simpl.onboarding.config.OnboardingProperties props;

    public RequestService(OnboardingRequestRepository requests, RequestDocumentRepository documents,
                          DocumentContentRepository contents, EidasDocumentRepository eidasDocuments,
                          RuleExecutionRepository executions, RequestCommentRepository comments,
                          TemplateRepository templates, DocumentTemplateRepository documentTemplates,
                          ValidationRuleRepository rules, ParticipantTypeRepository participantTypes,
                          MimeTypeRepository mimeTypes, ReferenceService reference, EvaluationService evaluation,
                          Clients clients, Mails mails, BusinessLog businessLog, Mapper mapper, JsonMapper json,
                          EntityManager em, eu.simpl.onboarding.config.OnboardingProperties props) {
        this.requests = requests;
        this.documents = documents;
        this.contents = contents;
        this.eidasDocuments = eidasDocuments;
        this.executions = executions;
        this.comments = comments;
        this.templates = templates;
        this.documentTemplates = documentTemplates;
        this.rules = rules;
        this.participantTypes = participantTypes;
        this.mimeTypes = mimeTypes;
        this.reference = reference;
        this.evaluation = evaluation;
        this.clients = clients;
        this.mails = mails;
        this.businessLog = businessLog;
        this.mapper = mapper;
        this.json = json;
        this.em = em;
        this.props = props;
    }

    // ---------- access ----------

    /** D6: NOTARY sees every request; an applicant only their own; anything else answers 404. */
    OnboardingRequest load(UUID id, Caller c) {
        OnboardingRequest r = requests.findById(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        if (c.isNotary() || Objects.equals(r.applicantId, c.subject())) {
            return r;
        }
        throw ApiException.notFound(NOT_FOUND);
    }

    private OnboardingRequest loadAsOwner(UUID id, Caller c) {
        OnboardingRequest r = requests.findById(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        if (Objects.equals(r.applicantId, c.subject())) {
            return r;
        }
        if (c.isNotary()) {
            throw ApiException.forbidden("Only the applicant can do this operation");
        }
        throw ApiException.notFound(NOT_FOUND);
    }

    private OnboardingRequest loadAsNotary(UUID id, Caller c) {
        OnboardingRequest r = load(id, c);
        if (!c.isNotary()) {
            throw ApiException.forbidden("Only a NOTARY can do this operation");
        }
        return r;
    }

    // ---------- create ----------

    @Transactional
    public RequestDto create(CreateRequestInput in, Caller c) {
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        String organization = Checks.text(in.organization(), "organization", 255);
        String contactEmail = Checks.email(in.contactEmail(), "contactEmail");
        Template t = resolveTemplate(in);
        String key = organization.toLowerCase(Locale.ROOT);
        boolean duplicate = requests.findByApplicantId(c.subject()).stream()
                .anyMatch(o -> o.status != RequestStatus.REJECTED
                        && o.organization.trim().toLowerCase(Locale.ROOT).equals(key));
        if (duplicate) {
            throw ApiException.conflict(DUPLICATE_ORG);
        }
        Instant now = Instant.now();
        OnboardingRequest r = new OnboardingRequest();
        r.id = UUID.randomUUID();
        r.applicantId = c.subject();
        r.applicantUsername = c.username();
        r.applicantFirstName = c.firstName();
        r.applicantLastName = c.lastName();
        r.applicantEmail = c.email();
        r.applicantAuthProvider = c.authProvider();
        r.organization = organization;
        r.contactEmail = contactEmail;
        r.participantTypeId = t.participantTypeId;
        r.templateId = t.id;
        r.applicationInstructions = t.applicationInstructions;
        r.status = RequestStatus.IN_PROGRESS;
        r.expirationTimeframe = t.expirationTimeframe;
        r.expirationUnit = t.expirationUnit;
        r.identityAttributes = new ArrayList<>(t.identityAttributes);
        r.createdAt = now;
        r.updatedAt = now;
        r.lastStatusUpdateAt = now;
        requests.save(r);

        Map<UUID, RequestDocument> byTemplate = new HashMap<>();
        for (DocumentTemplate d : documentTemplates.findByTemplateIdOrderByPosition(t.id)) {
            RequestDocument doc = new RequestDocument();
            doc.id = UUID.randomUUID();
            doc.requestId = r.id;
            doc.documentTemplateId = d.id;
            doc.name = d.name;
            doc.description = d.description;
            doc.mimeTypeId = d.mimeTypeId;
            doc.mimeValue = mimeTypes.findById(d.mimeTypeId).map(m -> m.value).orElse(null);
            doc.docType = d.docType;
            doc.mandatory = d.mandatory;
            doc.position = d.position;
            doc.createdAt = now;
            doc.updatedAt = now;
            documents.save(doc);
            byTemplate.put(d.id, doc);
        }
        // D8: snapshot of the template's active rules valid today.
        int position = 0;
        for (ValidationRuleEntity e : rules.findByTemplateIdOrderByPosition(t.id)) {
            RuleDef def = json.readValue(e.definition, RuleDef.class);
            if (!def.isActiveAt(now)) {
                continue;
            }
            List<UUID> docTemplates = new ArrayList<>();
            def.collectDocumentTemplates(docTemplates);
            RuleExecution x = new RuleExecution();
            x.id = UUID.randomUUID();
            x.requestId = r.id;
            x.documentId = docTemplates.stream().map(byTemplate::get).filter(Objects::nonNull)
                    .map(d -> d.id).findFirst().orElse(null);
            x.ruleId = e.id;
            x.ruleType = def.ruleType();
            x.name = def.name();
            x.requiredRule = Boolean.TRUE.equals(def.required());
            x.forApproval = Boolean.TRUE.equals(def.forApproval());
            x.ruleSnapshot = e.definition;
            x.status = ExecutionStatus.NOT_EXECUTED;
            x.position = position++;
            executions.save(x);
        }
        ParticipantType type = participantTypes.findById(t.participantTypeId).orElse(null);
        businessLog.record(BusinessLog.CREATED).user(c.subject())
                .with("onboarding_request_id", r.id)
                .with("organization_name", r.organization)
                .with("participant_type", type == null ? null : type.value)
                .with("applicant_account_id", r.applicantId)
                .write();
        em.flush();
        return mapper.request(r);
    }

    private Template resolveTemplate(CreateRequestInput in) {
        Ref tpl = in.onboardingProcedureTemplate();
        if (tpl != null && tpl.id() != null) {
            return templates.findById(tpl.id())
                    .orElseThrow(() -> ApiException.badRequest("Invalid value for onboardingProcedureTemplate"));
        }
        Ref type = in.participantType();
        if (type == null || (type.id() == null && type.value() == null)) {
            throw ApiException.badRequest("The field participantType is required");
        }
        Optional<ParticipantType> p = type.id() != null ? participantTypes.findById(type.id())
                : participantTypes.findByValue(type.value().trim());
        ParticipantType pt = p.orElseThrow(() -> ApiException.badRequest("Invalid value for participantType"));
        return templates.findByParticipantTypeId(pt.id).orElseThrow(() -> ApiException.badRequest(
                "No onboarding procedure template exists for participant type " + pt.value));
    }

    // ---------- read ----------

    @Transactional(readOnly = true)
    public RequestDto get(UUID id, Caller c) {
        return mapper.request(load(id, c));
    }

    public record Filter(String status, String organization, String email, String creationFrom, String creationTo,
                         String updateFrom, String updateTo, String lastStatusFrom, String lastStatusTo) {
    }

    @Transactional(readOnly = true)
    public RequestPage search(Caller c, Integer page, Integer size, List<String> sort, Filter f) {
        Checks.pageArgs(page, size);
        int p = page == null ? 0 : page;
        int s = Math.min(size == null ? 10 : size, ReferenceService.MAX_PAGE_SIZE);
        CriteriaBuilder cb = em.getCriteriaBuilder();

        CriteriaQuery<OnboardingRequest> q = cb.createQuery(OnboardingRequest.class);
        Root<OnboardingRequest> root = q.from(OnboardingRequest.class);
        q.where(predicates(cb, root, c, f));
        q.orderBy(orders(cb, root, sort));
        TypedQuery<OnboardingRequest> tq = em.createQuery(q);
        long offset = (long) p * s;
        List<OnboardingRequest> list;
        if (offset > ReferenceService.MAX_OFFSET) {
            list = List.of();
        } else {
            tq.setFirstResult((int) offset);
            tq.setMaxResults(s);
            list = tq.getResultList();
        }

        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<OnboardingRequest> croot = cq.from(OnboardingRequest.class);
        cq.select(cb.count(croot)).where(predicates(cb, croot, c, f));
        long total = em.createQuery(cq).getSingleResult();
        long pages = (total + s - 1) / s;
        List<RequestDto> content = mapper.requests(list);
        return new RequestPage(content, new PageMeta(s, p, total, pages), content.isEmpty());
    }

    private Predicate[] predicates(CriteriaBuilder cb, Root<OnboardingRequest> root, Caller c, Filter f) {
        List<Predicate> ps = new ArrayList<>();
        if (!c.isNotary()) {
            ps.add(cb.equal(root.get("applicantId"), c.subject()));
        }
        if (f.status() != null && !f.status().isBlank()) {
            List<RequestStatus> statuses = new ArrayList<>();
            for (String v : f.status().split(",")) {
                statuses.add(Checks.enumValue(RequestStatus.class, v.trim(), "status"));
            }
            ps.add(root.get("status").in(statuses));
        }
        if (f.organization() != null && !f.organization().isBlank()) {
            Checks.text(f.organization(), "organization", 255);
            ps.add(cb.like(cb.lower(root.get("organization")), "%" + like(f.organization().trim()) + "%", '\\'));
        }
        if (f.email() != null && !f.email().isBlank()) {
            String e = Checks.text(f.email(), "email", 255).toLowerCase(Locale.ROOT);
            // D34: exact, case-insensitive, on the applicant's e-mail only.
            ps.add(cb.equal(cb.lower(root.get("applicantEmail")), e));
        }
        range(cb, root, ps, "createdAt", f.creationFrom(), f.creationTo(), "creationTimestamp");
        range(cb, root, ps, "updatedAt", f.updateFrom(), f.updateTo(), "updateTimestamp");
        range(cb, root, ps, "lastStatusUpdateAt", f.lastStatusFrom(), f.lastStatusTo(), "lastStatusUpdateTimestamp");
        return ps.toArray(new Predicate[0]);
    }

    private static String like(String v) {
        return v.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static void range(CriteriaBuilder cb, Root<OnboardingRequest> root, List<Predicate> ps, String field,
                              String from, String to, String name) {
        Instant a = Checks.instant(from, name + "From");
        Instant b = Checks.instant(to, name + "To");
        if (a != null) {
            ps.add(cb.greaterThanOrEqualTo(root.get(field), a));
        }
        if (b != null) {
            ps.add(cb.lessThanOrEqualTo(root.get(field), b));
        }
    }

    private static List<Order> orders(CriteriaBuilder cb, Root<OnboardingRequest> root, List<String> sort) {
        List<Order> out = new ArrayList<>();
        List<String> parts = sort == null || sort.isEmpty() ? List.of("creationTimestamp,ASC")
                : sort.size() == 2 && List.of("ASC", "DESC").contains(sort.get(1).trim().toUpperCase(Locale.ROOT))
                ? List.of(sort.get(0) + "," + sort.get(1)) : sort;
        for (String s : parts) {
            String[] p = s.split(",");
            String field = SORT_FIELDS.get(p[0].trim());
            if (field == null) {
                throw ApiException.badRequest("Invalid value for sort");
            }
            boolean desc = false;
            if (p.length > 1) {
                String d = p[1].trim().toUpperCase(Locale.ROOT);
                if (!d.equals("ASC") && !d.equals("DESC")) {
                    throw ApiException.badRequest("Invalid value for sort");
                }
                desc = d.equals("DESC");
            }
            out.add(desc ? cb.desc(root.get(field)) : cb.asc(root.get(field)));
        }
        out.add(cb.asc(root.get("id")));
        return out;
    }

    // ---------- update and delete ----------

    @Transactional
    public RequestDto update(UUID id, UpdateRequestInput in, Caller c) {
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        OnboardingRequest r = load(id, c);
        // D6, SIMPL-22405/AC7: the applicant may set only credentialId.
        if (!c.isNotary() && (in.expirationTimeframe() != null || in.expirationTimeframeTimeUnit() != null)) {
            throw ApiException.badRequest("The applicant may update only credentialId");
        }
        if (in.expirationTimeframe() != null) {
            r.expirationTimeframe = Checks.timeframe(in.expirationTimeframe(), "expirationTimeframe");
        }
        if (in.expirationTimeframeTimeUnit() != null) {
            r.expirationUnit = Checks.enumValue(TimeUnitValue.class, in.expirationTimeframeTimeUnit(),
                    "expirationTimeframeTimeUnit");
        }
        if (in.credentialId() != null) {
            String credentialId = in.credentialId().trim();
            if (credentialId.length() > 255 || !Base58.isSha384Id(credentialId)) {
                throw ApiException.badRequest("Invalid value for credentialId");
            }
            if (r.status != RequestStatus.APPROVED) {
                throw ApiException.conflict(NOT_PERMITTED);
            }
            r.credentialId = credentialId;
        }
        r.updatedAt = Instant.now();
        return mapper.request(r);
    }

    @Transactional
    public void delete(UUID id, Caller c) {
        OnboardingRequest r = load(id, c);
        boolean owner = Objects.equals(r.applicantId, c.subject());
        if (c.isNotary() && !owner) {
            if (!r.status.isFinal()) {
                throw ApiException.conflict(NOT_PERMITTED);
            }
        } else if (owner) {
            if (r.status.isFinal()) {
                throw ApiException.conflict(NOT_PERMITTED);
            }
        } else {
            throw ApiException.forbidden("The user is not allowed to delete this onboarding request");
        }
        purge(r, c.subject());
    }

    /** Deletes a request and everything it owns, and writes the deletion business log (D13, SIMPL-31516). */
    @Transactional
    public void purge(OnboardingRequest r, String actorId) {
        List<RequestDocument> docs = documents.findByRequestIdOrderByPosition(r.id);
        List<UUID> docIds = docs.stream().map(d -> d.id).toList();
        executions.deleteAll(executions.findByRequestIdOrderByPosition(r.id));
        comments.deleteAll(comments.findByRequestIdOrderByCreatedAtDesc(r.id));
        contents.deleteAllById(contents.findAllById(docIds).stream().map(d -> d.documentId).toList());
        eidasDocuments.deleteAllById(eidasDocuments.findAllById(docIds).stream().map(d -> d.documentId).toList());
        documents.deleteAll(docs);
        requests.delete(r);
        ParticipantType type = participantTypes.findById(r.participantTypeId).orElse(null);
        BusinessLog.Record rec = businessLog.record(BusinessLog.DELETED);
        (actorId == null ? rec.system() : rec.user(actorId))
                .with("onboarding_request_id", r.id)
                .with("organization_name", r.organization)
                .with("participant_type", type == null ? null : type.value)
                .with("creation_date", r.createdAt)
                .with("participant_id", r.status == RequestStatus.APPROVED ? r.participantId : null)
                .write();
    }

    // ---------- status changes ----------

    /** Moves the request to a new status, writes the business log and sends the applicant e-mail (D20, D29). */
    void changeStatus(OnboardingRequest r, RequestStatus to, String actorId) {
        RequestStatus from = r.status;
        Instant now = Instant.now();
        r.status = to;
        r.lastStatusUpdateAt = now;
        r.updatedAt = now;
        ParticipantType type = participantTypes.findById(r.participantTypeId).orElse(null);
        BusinessLog.Record rec = businessLog.record(BusinessLog.STATUS_CHANGE);
        (actorId == null ? rec.system() : rec.user(actorId))
                .with("onboarding_request_id", r.id)
                .with("organization_name", r.organization)
                .with("participant_type", type == null ? null : type.value)
                .with("previous_status", from)
                .with("new_status", to)
                .write();
        if (to == RequestStatus.APPROVED || to == RequestStatus.REJECTED || to == RequestStatus.IN_PROGRESS) {
            if (to == RequestStatus.REJECTED && EXPIRED_CAUSE.equals(r.rejectionCause)) {
                mails.expired(r);
            } else {
                mails.statusChanged(r);
            }
        }
        if (to == RequestStatus.IN_REVIEW) {
            mails.notaries(r, to);
        }
    }

    @Transactional
    public RequestDto submit(UUID id, Caller c) {
        OnboardingRequest r = loadAsOwner(id, c);
        if (r.status != RequestStatus.IN_PROGRESS) {
            throw ApiException.badRequest(NOT_PERMITTED);
        }
        boolean missing = documents.findByRequestIdOrderByPosition(id).stream()
                .anyMatch(d -> d.mandatory && !d.hasContent());
        if (missing) {
            throw ApiException.badRequest("Missing mandatory documents");
        }
        changeStatus(r, RequestStatus.EVALUATING, c.subject());
        evaluation.afterCommit(r.id, false);
        return mapper.request(r);
    }

    @Transactional
    public RequestDto approve(UUID id, Caller c) {
        OnboardingRequest r = loadAsNotary(id, c);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.badRequest(NOT_PERMITTED);
        }
        approveNow(r, c.subject());
        return mapper.request(r);
    }

    /** D17: IdP createParticipant, then the identity attributes, then the status, in one transaction. */
    void approveNow(OnboardingRequest r, String actorId) {
        UUID participantId = clients.createParticipant(r.organization, r.applicantId, r.applicantEmail, r.contactEmail);
        clients.assignIdentityAttributes(participantId, r.identityAttributes);
        r.participantId = participantId;
        changeStatus(r, RequestStatus.APPROVED, actorId);
    }

    @Transactional
    public RequestDto reject(UUID id, RejectInput in, Caller c) {
        OnboardingRequest r = loadAsNotary(id, c);
        String cause = Checks.text(in == null ? null : in.rejectionCause(), "rejectionCause", 255);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.badRequest(NOT_PERMITTED);
        }
        r.rejectionCause = cause;
        changeStatus(r, RequestStatus.REJECTED, c.subject());
        return mapper.request(r);
    }

    @Transactional
    public RequestDto requestRevision(UUID id, Caller c) {
        OnboardingRequest r = loadAsNotary(id, c);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.badRequest(NOT_PERMITTED);
        }
        changeStatus(r, RequestStatus.IN_PROGRESS, c.subject());
        return mapper.request(r);
    }

    @Transactional
    public void evaluateFaultRules(UUID id, Caller c) {
        OnboardingRequest r = loadAsNotary(id, c);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.badRequest(NOT_PERMITTED);
        }
        boolean anyFault = executions.findByRequestIdOrderByPosition(id).stream()
                .anyMatch(x -> x.status == ExecutionStatus.FAULT);
        if (!anyFault) {
            throw ApiException.badRequest("Validation rule executions in FAULT status not found");
        }
        changeStatus(r, RequestStatus.EVALUATING, c.subject());
        evaluation.afterCommit(r.id, true);
    }

    // ---------- comments ----------

    @Transactional
    public RequestDto addComment(UUID id, CommentInput in, Caller c) {
        OnboardingRequest r = load(id, c);
        String content = Checks.text(in == null ? null : in.content(), "content", 5000);
        boolean owner = Objects.equals(r.applicantId, c.subject());
        boolean allowed = owner ? r.status == RequestStatus.IN_PROGRESS
                : c.isNotary() && r.status == RequestStatus.IN_REVIEW;
        if (!allowed) {
            throw ApiException.conflict(NOT_PERMITTED);
        }
        RequestComment rc = new RequestComment();
        rc.id = UUID.randomUUID();
        rc.requestId = r.id;
        rc.author = c.username() != null ? c.username() : c.subject();
        rc.content = content;
        rc.createdAt = Instant.now();
        rc.updatedAt = rc.createdAt;
        comments.save(rc);
        r.updatedAt = rc.createdAt;
        em.flush();
        return mapper.request(r);
    }

    // ---------- documents ----------

    @Transactional
    public RequestDto requestAdditionalDocument(UUID id, AdditionalDocumentInput in, Caller c) {
        OnboardingRequest r = loadAsNotary(id, c);
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        String description = Checks.text(in.description(), "description", 255);
        Ref mime = Checks.required(in.mimeType(), "mimeType");
        if (mime.id() == null) {
            throw ApiException.badRequest("The field mimeType.id is required");
        }
        MimeType m = mimeTypes.findById(mime.id()).orElseThrow(() -> ApiException.badRequest("Invalid value for mimeType"));
        String name = in.name() == null || in.name().isBlank() ? description
                : Checks.text(in.name(), "name", 255);
        if (r.status != RequestStatus.IN_REVIEW) {
            throw ApiException.conflict(NOT_PERMITTED);
        }
        List<RequestDocument> existing = documents.findByRequestIdOrderByPosition(id);
        Instant now = Instant.now();
        RequestDocument d = new RequestDocument();
        d.id = UUID.randomUUID();
        d.requestId = id;
        d.name = name;
        d.description = description;
        d.mimeTypeId = m.id;
        d.mimeValue = m.value;
        d.docType = DocumentType.UPLOAD;
        d.mandatory = true;
        d.requestedByNotary = true;
        d.position = existing.stream().mapToInt(x -> x.position).max().orElse(-1) + 1;
        d.createdAt = now;
        d.updatedAt = now;
        documents.save(d);
        r.updatedAt = now;
        em.flush();
        return mapper.request(r);
    }

    @Transactional
    public RequestDto upload(UUID id, UploadInput in, Caller c) {
        OnboardingRequest r = loadAsOwner(id, c);
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        Checks.required(in.id(), "id");
        String filename = Checks.text(in.filename(), "filename", 255);
        if (in.content() == null || in.content().isEmpty()) {
            throw ApiException.badRequest("The field content is required");
        }
        byte[] bytes;
        try {
            bytes = Base64.getMimeDecoder().decode(in.content());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Invalid value for content");
        }
        RequestDocument d = documents.findById(in.id()).filter(x -> x.requestId.equals(id))
                .orElseThrow(() -> ApiException.badRequest("Invalid value for id"));
        if (r.status != RequestStatus.IN_PROGRESS) {
            throw ApiException.conflict(NOT_PERMITTED);
        }
        if (d.docType == DocumentType.EIDAS) {
            throw ApiException.badRequest("A document of type eIDAS cannot be uploaded");
        }
        if (bytes.length == 0) {
            throw ApiException.badRequest("The document is empty");
        }
        if (bytes.length > props.maxDocumentBytes()) {
            throw new ApiException(org.springframework.http.HttpStatus.CONTENT_TOO_LARGE,
                    "The document is larger than " + props.maxDocumentBytes() + " bytes");
        }
        if (!ContentTypes.matches(bytes, d.mimeValue)) {
            throw ApiException.badRequest("The document content does not match the MIME type " + d.mimeValue);
        }
        DocumentContent dc = contents.findById(d.id).orElseGet(DocumentContent::new);
        dc.documentId = d.id;
        dc.content = bytes;
        contents.save(dc);
        Instant now = Instant.now();
        d.filename = filename;
        d.filesize = bytes.length;
        d.contentVersion++;
        d.updatedAt = now;
        r.updatedAt = now;
        em.flush();
        return mapper.request(r);
    }

    @Transactional(readOnly = true)
    public DocumentDto getDocument(UUID id, UUID documentId, Caller c) {
        load(id, c);
        RequestDocument d = document(id, documentId);
        String content = d.hasContent()
                ? contents.findById(d.id).map(x -> Base64.getEncoder().encodeToString(x.content)).orElse(null)
                : null;
        Map<UUID, MimeType> mimes = mapper.mimeTypesById(List.of(d.mimeTypeId));
        List<RuleExecution> execs = executions.findByRequestIdOrderByPosition(id).stream()
                .filter(x -> d.id.equals(x.documentId)).toList();
        return mapper.document(d, mimes, execs, content);
    }

    @Transactional
    public void deleteDocument(UUID id, UUID documentId, Caller c) {
        OnboardingRequest r = loadAsOwner(id, c);
        RequestDocument d = document(id, documentId);
        if (r.status != RequestStatus.IN_PROGRESS) {
            throw ApiException.conflict(NOT_PERMITTED);
        }
        contents.findById(d.id).ifPresent(contents::delete);
        eidasDocuments.findById(d.id).ifPresent(eidasDocuments::delete);
        Instant now = Instant.now();
        d.filename = null;
        d.filesize = 0;
        d.contentVersion++;
        d.updatedAt = now;
        // D10: the executions of the document start again.
        for (RuleExecution x : executions.findByRequestIdOrderByPosition(id)) {
            if (d.id.equals(x.documentId) || touches(x, d.documentTemplateId)) {
                x.status = ExecutionStatus.NOT_EXECUTED;
                x.remarks = null;
                x.executionStart = null;
                x.executionEnd = null;
                x.executedContentVersion = null;
            }
        }
        r.updatedAt = now;
    }

    private boolean touches(RuleExecution x, UUID documentTemplateId) {
        if (documentTemplateId == null) {
            return false;
        }
        List<UUID> ids = new ArrayList<>();
        json.readValue(x.ruleSnapshot, RuleDef.class).collectDocumentTemplates(ids);
        return ids.contains(documentTemplateId);
    }

    private RequestDocument document(UUID requestId, UUID documentId) {
        return documents.findById(documentId).filter(d -> d.requestId.equals(requestId))
                .orElseThrow(() -> ApiException.notFound("Document not found"));
    }

    // ---------- eIDAS documents (D24, D53) ----------

    @Transactional(readOnly = true)
    public List<EidasAttributeDto> eidasAttributes(UUID id, UUID documentId, Caller c) {
        load(id, c);
        RequestDocument d = document(id, documentId);
        if (d.docType != DocumentType.EIDAS) {
            throw ApiException.badRequest(EIDAS_ONLY_READ);
        }
        return eidasDocuments.findById(d.id).map(e -> attributes(e.attributes)).orElse(List.of()).stream()
                .map(v -> {
                    EidasCatalogue.Entry entry = EidasCatalogue.byName(v.uri() != null ? v.uri() : v.friendlyName())
                            .or(() -> EidasCatalogue.byName(v.friendlyName())).orElse(null);
                    return entry != null ? mapper.eidasAttribute(entry, v.value())
                            : new EidasAttributeDto(null, v.uri(), v.friendlyName(), v.friendlyName(), null, null,
                            v.value());
                }).toList();
    }

    List<Clients.EidasValue> attributes(String stored) {
        if (stored == null || stored.isBlank()) {
            return List.of();
        }
        return json.readValue(stored, new TypeReference<List<Clients.EidasValue>>() { });
    }

    @Transactional
    public void fetchEidasAttributes(UUID id, UUID documentId, Caller c) {
        reference.requireEidasEnabled();
        OnboardingRequest r = loadAsOwner(id, c);
        RequestDocument d = document(id, documentId);
        if (d.docType != DocumentType.EIDAS) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, EIDAS_ONLY_FETCH, EIDAS_ONLY_FETCH);
        }
        if (r.status != RequestStatus.IN_PROGRESS) {
            throw ApiException.conflict(NOT_PERMITTED);
        }
        if (!c.isEidasLogin()) {
            throw new ApiException(org.springframework.http.HttpStatus.CONFLICT, EIDAS_LOGIN_ONLY, EIDAS_LOGIN_ONLY);
        }
        List<Clients.EidasValue> values = clients.eidasAttributes(c.token());
        String stored = json.writeValueAsString(values);
        EidasDocument e = eidasDocuments.findById(d.id).orElseGet(EidasDocument::new);
        e.documentId = d.id;
        e.attributes = stored;
        e.fetchedAt = Instant.now();
        eidasDocuments.save(e);
        byte[] bytes = stored.getBytes(StandardCharsets.UTF_8);
        DocumentContent dc = contents.findById(d.id).orElseGet(DocumentContent::new);
        dc.documentId = d.id;
        dc.content = bytes;
        contents.save(dc);
        d.filename = "eidas-attributes.json";
        d.filesize = bytes.length;
        d.contentVersion++;
        d.updatedAt = e.fetchedAt;
        r.updatedAt = e.fetchedAt;
    }

    // ---------- identity attributes ----------

    @Transactional(readOnly = true)
    public List<IdentityAttributeDto> identityAttributes(UUID id, Caller c) {
        return mapper.identityAttributes(load(id, c).identityAttributes);
    }

    @Transactional
    public void setIdentityAttributes(UUID id, List<IdentityAttributeInput> in, Caller c) {
        OnboardingRequest r = loadAsNotary(id, c);
        List<String> codes = TemplateService.codes(Checks.required(in, "identityAttributes"));
        if (r.status.isFinal()) {
            throw ApiException.conflict(NOT_PERMITTED);
        }
        r.identityAttributes = codes;
        r.updatedAt = Instant.now();
    }

    // ---------- user ----------

    @Transactional(readOnly = true)
    public UserOnboardingDataDto userOnboardingData(Caller c) {
        String organization = requests.findByApplicantId(c.subject()).stream()
                .max(Comparator.comparing(r -> r.createdAt)).map(r -> r.organization).orElse(null);
        return new UserOnboardingDataDto(c.username(), c.firstName(), c.lastName(), c.email(), organization);
    }

    /** Used by the jobs. */
    List<OnboardingRequest> byApplicant(String applicantId) {
        return requests.findByApplicantId(applicantId);
    }

    static Map<UUID, List<RuleExecution>> byDocument(List<RuleExecution> list) {
        return list.stream().filter(x -> x.documentId != null).collect(Collectors.groupingBy(x -> x.documentId));
    }
}
