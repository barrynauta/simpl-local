package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.PageDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.api.Dtos.RequestPageDto;
import eu.simpl.onboarding.client.KeycloakAdminClient;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.Checks;
import eu.simpl.onboarding.domain.Enums.ExecutionStatus;
import eu.simpl.onboarding.domain.Enums.ParticipantTypeValue;
import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.domain.Enums.RuleType;
import eu.simpl.onboarding.domain.Enums.TimeUnit;
import eu.simpl.onboarding.domain.RuleSnapshot;
import eu.simpl.onboarding.domain.StateMachine;
import eu.simpl.onboarding.domain.StateMachine.Action;
import eu.simpl.onboarding.persistence.CommentEntity;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RuleEntity;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.simpl.onboarding.persistence.TemplateEntity;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Body;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

/** Creating, finding, reading, changing and deleting onboarding requests, and comments (D6, D10, D12-D16, D18). */
@Service
public class RequestService {

    private static final Logger LOG = LoggerFactory.getLogger(RequestService.class);
    static final String DUPLICATE_ORG =
            "It is not possible to create multiple onboarding requests with the same organisation name";
    static final String NOT_FOUND = "Onboarding request not found";
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern NOT_BLANK = Pattern.compile("\\S");
    private static final Map<String, String> SORT = Map.ofEntries(Map.entry("id", "id"),
            Map.entry("creationTimestamp", "createdAt"), Map.entry("updateTimestamp", "updatedAt"),
            Map.entry("lastStatusUpdateTimestamp", "lastStatusUpdateAt"), Map.entry("organization", "organization"),
            Map.entry("status", "status"), Map.entry("contactEmail", "contactEmail"),
            Map.entry("applicant.email", "applicantEmail"), Map.entry("email", "applicantEmail"),
            Map.entry("participantType", "participantType"));

    private final Repositories.Requests requests;
    private final Repositories.Templates templates;
    private final Repositories.DocumentTemplates documentTemplates;
    private final Repositories.Rules rules;
    private final Repositories.Documents documents;
    private final Repositories.Comments comments;
    private final Repositories.Executions executions;
    private final Repositories.AccountDeletions accountDeletions;
    private final KeycloakAdminClient keycloak;
    private final TemplateService templateService;
    private final Views views;
    private final BusinessLog log;
    private final OnboardingProperties props;
    private final TransactionTemplate tx;

    public RequestService(Repositories.Requests requests, Repositories.Templates templates,
                          Repositories.DocumentTemplates documentTemplates, Repositories.Rules rules,
                          Repositories.Documents documents, Repositories.Comments comments,
                          Repositories.Executions executions, Repositories.AccountDeletions accountDeletions,
                          KeycloakAdminClient keycloak, TemplateService templateService, Views views,
                          BusinessLog log, OnboardingProperties props, TransactionTemplate tx) {
        this.requests = requests;
        this.templates = templates;
        this.documentTemplates = documentTemplates;
        this.rules = rules;
        this.documents = documents;
        this.comments = comments;
        this.executions = executions;
        this.accountDeletions = accountDeletions;
        this.keycloak = keycloak;
        this.templateService = templateService;
        this.views = views;
        this.log = log;
        this.props = props;
        this.tx = tx;
    }

    // ---- access (D6) ----

    /** The request as the caller may see it: NOTARY reaches every request, APPLICANT only its own (else 404). */
    public RequestEntity load(String id, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        return load(requestId, caller);
    }

    public RequestEntity load(UUID requestId, Caller caller) {
        RequestEntity r = requests.findById(requestId).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        if (!caller.isNotary() && !r.getOwnerSub().equals(caller.sub())) {
            throw ApiException.notFound(NOT_FOUND);
        }
        return r;
    }

    public static void require(Action action, RequestEntity r) {
        if (!StateMachine.allowed(action, RequestStatus.valueOf(r.getStatus()))) {
            throw ApiException.notPermitted();
        }
    }

    // ---- create (D14, D15, D59) ----

    record CreateInput(String organization, String contactEmail, ParticipantTypeValue participantType) {
    }

    public RequestDto create(JsonNode json, Caller caller) {
        CreateInput in = parseCreate(json);
        TemplateEntity t = templates.findByParticipantType(in.participantType().name())
                .orElseThrow(() -> ApiException.invalid("No onboarding procedure template exists for participant"
                        + " type " + in.participantType().name()));
        UUID id = tx.execute(s -> save(in, t.getId(), caller));
        if (!caller.isApplicant()) {
            try {
                keycloak.makeApplicant(caller.sub());
            } catch (RuntimeException e) {
                LOG.warn("APPLICANT role assignment failed, request {} is deleted again", id);
                tx.executeWithoutResult(s -> requests.deleteNow(id));
                throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE,
                        "The identity provider could not assign the APPLICANT role");
            }
        }
        log.event(BusinessLog.CREATED, caller.username()).request(id).put("toStatus", RequestStatus.IN_PROGRESS.name())
                .log();
        return tx.execute(s -> views.request(requests.findById(id).orElseThrow()));
    }

    static CreateInput parseCreate(JsonNode json) {
        Body body = Body.object(json).allow(Set.of("participantType", "organization", "contactEmail"),
                Set.of("onboardingProcedureTemplate", "applicant"));
        if (body.has("applicant")) {
            JsonNode a = body.raw("applicant");
            if (a.isObject()) {
                for (String f : List.of("username", "password")) {
                    if (a.has(f)) {
                        throw ApiException.invalid("Property 'applicant." + f + "' is not accepted");
                    }
                }
            }
            Body.object(a, "applicant").allow(Set.of(), Set.of("firstName", "lastName", "email"));
        }
        String organization = body.str("organization", true, 1, 255);
        if (!NOT_BLANK.matcher(organization).find()) {
            throw ApiException.invalid("Property 'organization' must not be blank");
        }
        String contactEmail = body.str("contactEmail", true, 1, 255);
        if (!EMAIL.matcher(contactEmail).matches()) {
            throw ApiException.invalid("Property 'contactEmail' must be an e-mail address");
        }
        Body pt = body.child("participantType", true).allow(Set.of("value"), Set.of("id", "label"));
        ParticipantTypeValue type = pt.enumValue("value", ParticipantTypeValue.class, true);
        return new CreateInput(organization.strip(), contactEmail, type);
    }

    private UUID save(CreateInput in, UUID templateId, Caller caller) {
        TemplateEntity t = templates.findById(templateId)
                .orElseThrow(() -> ApiException.invalid("No onboarding procedure template exists for participant"
                        + " type " + in.participantType().name()));
        String key = Checks.organisationKey(in.organization());
        if (requests.existsByOwnerSubAndOrganizationKey(caller.sub(), key)) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, DUPLICATE_ORG);
        }
        if (requests.countByOwnerSub(caller.sub()) >= props.maxRequestsPerApplicant()) {
            throw new ApiException(ProblemType.LIMIT_REACHED, "An applicant may hold at most "
                    + props.maxRequestsPerApplicant() + " onboarding requests");
        }
        Instant now = MimeTypeService.now();
        RequestEntity r = new RequestEntity();
        r.setId(UUID.randomUUID());
        r.setOwnerSub(caller.sub());
        r.setApplicantUsername(caller.username());
        r.setApplicantFirstName(caller.firstName());
        r.setApplicantLastName(caller.lastName());
        r.setApplicantEmail(caller.email());
        r.setAuthProvider(caller.authProvider().name());
        r.setParticipantType(in.participantType().name());
        r.setTemplateId(t.getId());
        r.setOrganization(in.organization());
        r.setOrganizationKey(key);
        r.setContactEmail(in.contactEmail());
        r.setStatus(RequestStatus.IN_PROGRESS.name());
        r.setExpirationTimeframe(t.getExpirationTimeframe());
        r.setExpirationUnit(t.getExpirationUnit());
        r.setSubmitCount(0);
        r.setCreatedAt(now);
        r.setUpdatedAt(now);
        r.setLastStatusUpdateAt(now);
        r.getIdentityAttributes().addAll(t.getIdentityAttributes());
        requests.save(r);
        Map<UUID, UUID> slotOf = new HashMap<>();
        int pos = 0;
        for (DocumentTemplateEntity dt : documentTemplates.findByTemplateIdOrderByPositionAsc(t.getId())) {
            DocumentEntity d = new DocumentEntity();
            d.setId(UUID.randomUUID());
            d.setRequestId(r.getId());
            d.setPosition(pos++);
            d.setDocumentTemplateId(dt.getId());
            d.setDtName(dt.getName());
            d.setDtDescription(dt.getDescription());
            d.setDtCreatedAt(dt.getCreatedAt());
            d.setDtUpdatedAt(dt.getUpdatedAt());
            d.setDescription(dt.getDescription());
            d.setMimeTypeId(dt.getMimeTypeId());
            d.setMandatory(dt.getMandatory());
            d.setType(dt.getType());
            d.setRequestedByNotary(false);
            d.setCreatedAt(now);
            d.setUpdatedAt(now);
            documents.save(d);
            slotOf.put(dt.getId(), d.getId());
        }
        snapshotRules(r.getId(), t.getId(), slotOf, now);
        requests.flush();
        return r.getId();
    }

    /** D8: copy every rule of the template that is active and valid now into the request. */
    private void snapshotRules(UUID requestId, UUID templateId, Map<UUID, UUID> slotOf, Instant now) {
        int pos = 0;
        List<RuleEntity> top = new ArrayList<>(rules.findByTemplateIdAndParentIdIsNull(templateId));
        top.sort((a, b) -> Integer.compare(a.getPosition(), b.getPosition()));
        for (RuleEntity rule : top) {
            boolean valid = Boolean.TRUE.equals(rule.getActive()) && !rule.getValidSince().isAfter(now)
                    && (rule.getValidTo() == null || now.isBefore(rule.getValidTo()));
            if (!valid) {
                continue;
            }
            RuleSnapshot snap = snapshot(rule, slotOf);
            List<UUID> docs = snap.documentIds();
            RuleExecutionEntity e = new RuleExecutionEntity();
            e.setId(UUID.randomUUID());
            e.setRequestId(requestId);
            e.setSourceRuleId(rule.getId());
            e.setAnchorDocumentId(docs.isEmpty() ? null : docs.get(0));
            e.setDocumentIds(docs.stream().map(UUID::toString).collect(Collectors.joining(",")));
            e.setPosition(pos++);
            e.setDefinition(snap.toJson());
            e.setRequired(Boolean.TRUE.equals(rule.getRequired()));
            e.setForApproval(Boolean.TRUE.equals(rule.getForApproval()));
            e.setStatus(ExecutionStatus.NOT_EXECUTED.name());
            executions.save(e);
        }
    }

    private RuleSnapshot snapshot(RuleEntity rule, Map<UUID, UUID> slotOf) {
        List<RuleSnapshot> children = null;
        if (RuleType.COMPOSITE.name().equals(rule.getRuleType())) {
            children = rules.findByParentIdOrderByPositionAsc(rule.getId()).stream().map(c -> snapshot(c, slotOf))
                    .toList();
        }
        UUID doc = rule.getDocumentTemplateId() == null ? null : slotOf.get(rule.getDocumentTemplateId());
        return new RuleSnapshot(rule.getId(), rule.getRuleType(), rule.getName(), rule.getDescription(), doc,
                rule.getValidationUri(), rule.getStrategy(), rule.getEidasPersonType(), rule.getEidasAttributeId(),
                rule.getEidasCondition(), rule.getEidasValue(), children);
    }

    // ---- search (D6, D16, D34, D64) ----

    public record Filter(String email, String organization, RequestStatus status, Instant creationFrom,
                         Instant creationTo, Instant updateFrom, Instant updateTo, Instant lastStatusFrom,
                         Instant lastStatusTo) {
    }

    public static Filter filter(Map<String, String> q) {
        String email = maxLen(q.get("email"), "email");
        String org = maxLen(q.get("organization"), "organization");
        RequestStatus status = null;
        if (q.get("status") != null && !q.get("status").isEmpty()) {
            try {
                status = RequestStatus.valueOf(q.get("status"));
            } catch (IllegalArgumentException e) {
                throw ApiException.invalid("Query parameter 'status' has an unknown value");
            }
        }
        return new Filter(email, org, status, time(q, "creationTimestampFrom"), time(q, "creationTimestampTo"),
                time(q, "updateTimestampFrom"), time(q, "updateTimestampTo"), time(q, "lastStatusUpdateTimestampFrom"),
                time(q, "lastStatusUpdateTimestampTo"));
    }

    private static String maxLen(String v, String name) {
        if (v != null && v.length() > 255) {
            throw ApiException.invalid("Query parameter '" + name + "' has more than 255 characters");
        }
        return v == null || v.isEmpty() ? null : v;
    }

    private static Instant time(Map<String, String> q, String name) {
        String v = q.get(name);
        if (v == null || v.isEmpty()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(v.trim().replace(' ', 'T')).toInstant();
        } catch (DateTimeParseException e) {
            throw ApiException.invalid("Query parameter '" + name + "' must be an RFC 3339 date-time");
        }
    }

    @Transactional(readOnly = true)
    public RequestPageDto search(Map<String, String> query, String[] sort, Caller caller) {
        Paging paging = Paging.of(query.get("page"), query.get("size"), sort, "creationTimestamp,ASC", SORT);
        Filter f = filter(query);
        Specification<RequestEntity> spec = (root, cq, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (!caller.isNotary()) {
                ps.add(cb.equal(root.get("ownerSub"), caller.sub()));
            }
            if (f.email() != null) {
                ps.add(cb.like(cb.lower(root.get("applicantEmail")), like(f.email()), '\\'));
            }
            if (f.organization() != null) {
                ps.add(cb.like(cb.lower(root.get("organization")), like(f.organization()), '\\'));
            }
            if (f.status() != null) {
                ps.add(cb.equal(root.get("status"), f.status().name()));
            }
            range(ps, cb, root.get("createdAt"), f.creationFrom(), f.creationTo());
            range(ps, cb, root.get("updatedAt"), f.updateFrom(), f.updateTo());
            range(ps, cb, root.get("lastStatusUpdateAt"), f.lastStatusFrom(), f.lastStatusTo());
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Page<RequestEntity> page = requests.findAll(spec, paging.pageRequest());
        List<RequestDto> content = views.requests(page.getContent());
        return new RequestPageDto(content, new PageDto(paging.size(), paging.page(), page.getTotalElements(),
                page.getTotalPages()), content.isEmpty());
    }

    private static String like(String s) {
        String escaped = s.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static void range(List<Predicate> ps, jakarta.persistence.criteria.CriteriaBuilder cb,
                              jakarta.persistence.criteria.Path<Instant> path, Instant from, Instant to) {
        if (from != null) {
            ps.add(cb.greaterThanOrEqualTo(path, from));
        }
        if (to != null) {
            ps.add(cb.lessThanOrEqualTo(path, to));
        }
    }

    // ---- read, patch, delete ----

    @Transactional(readOnly = true)
    public RequestDto get(String id, Caller caller) {
        return views.request(load(id, caller));
    }

    @Transactional
    public RequestDto patch(String id, JsonNode json, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        Body body = Body.object(json).allow(Set.of("expirationTimeframe", "expirationTimeframeTimeUnit",
                "credentialId"), Set.of());
        Long timeframe = body.integer("expirationTimeframe", false, 1, 1000);
        TimeUnit unit = body.enumValue("expirationTimeframeTimeUnit", TimeUnit.class, false);
        String credentialId = body.str("credentialId", false, 1, 255);
        boolean expiration = timeframe != null || unit != null;
        if (!expiration && credentialId == null) {
            throw ApiException.invalid("The request body sets no property");
        }
        if (expiration && !caller.isNotary()) {
            throw ApiException.invalid("Only the NOTARY may change the expiration timeframe");
        }
        if (credentialId != null && !Checks.isCredentialId(credentialId)) {
            throw ApiException.invalid("Property 'credentialId' must be base58btc decoding to 48 bytes");
        }
        RequestEntity r = load(requestId, caller);
        if (expiration) {
            require(Action.SET_EXPIRATION, r);
        }
        if (credentialId != null) {
            require(Action.SET_CREDENTIAL, r);
        }
        if (timeframe != null) {
            r.setExpirationTimeframe(timeframe.intValue());
        }
        if (unit != null) {
            r.setExpirationUnit(unit.name());
        }
        if (credentialId != null) {
            r.setCredentialId(credentialId);
        }
        r.setUpdatedAt(MimeTypeService.now());
        requests.saveAndFlush(r);
        return views.request(r);
    }

    @Transactional
    public void delete(String id, Caller caller) {
        RequestEntity r = load(id, caller);
        require(caller.isNotary() ? Action.NOTARY_DELETE : Action.APPLICANT_DELETE, r);
        requests.deleteNow(r.getId());
        log.event(BusinessLog.DELETED, caller.username()).request(r.getId()).put("fromStatus", r.getStatus()).log();
    }

    // ---- comments (D10, D25, D61) ----

    @Transactional
    public RequestDto addComment(String id, JsonNode json, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        Body body = Body.object(json).allow(Set.of("content"), Set.of("id", "author", "creationTimestamp",
                "updateTimestamp"));
        String content = body.plainText("content", true, 1, 5000);
        RequestEntity r = load(requestId, caller);
        require(caller.isNotary() ? Action.NOTARY_COMMENT : Action.APPLICANT_COMMENT, r);
        Instant now = MimeTypeService.now();
        CommentEntity c = new CommentEntity();
        c.setId(UUID.randomUUID());
        c.setRequestId(r.getId());
        c.setAuthor(author(caller));
        c.setContent(content);
        c.setCreatedAt(now);
        c.setUpdatedAt(now);
        comments.save(c);
        requests.touch(r.getId(), now);
        requests.flush();
        return views.request(requests.findById(r.getId()).orElseThrow());
    }

    static String author(Caller caller) {
        String name = ((caller.firstName() == null ? "" : caller.firstName()) + " "
                + (caller.lastName() == null ? "" : caller.lastName())).strip();
        return name.isEmpty() ? caller.username() : name;
    }

    // ---- identity attributes of a request (D17, D73) ----

    @Transactional(readOnly = true)
    public List<IdentityAttributeDto> identityAttributes(String id, Caller caller) {
        return load(id, caller).getIdentityAttributes().stream().map(IdentityAttributeDto::new).toList();
    }

    @Transactional
    public void replaceIdentityAttributes(String id, JsonNode json, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        List<String> codes = TemplateService.codes(json);
        templateService.checkCodes(codes);
        RequestEntity r = load(requestId, caller);
        require(Action.REPLACE_IDENTITY_ATTRIBUTES, r);
        r.getIdentityAttributes().clear();
        r.getIdentityAttributes().addAll(codes);
        r.setUpdatedAt(MimeTypeService.now());
        requests.saveAndFlush(r);
        log.event(BusinessLog.IDENTITY_ATTRIBUTES_CHANGED, caller.username()).request(r.getId()).log();
    }

    // ---- DELETE /user (D13) ----

    @Transactional
    public void markAccountForDeletion(Caller caller) {
        if (!accountDeletions.existsById(caller.sub())) {
            eu.simpl.onboarding.persistence.AccountDeletionEntity a =
                    new eu.simpl.onboarding.persistence.AccountDeletionEntity();
            a.setUserSub(caller.sub());
            a.setRequestedAt(Instant.now());
            accountDeletions.save(a);
        }
    }
}
