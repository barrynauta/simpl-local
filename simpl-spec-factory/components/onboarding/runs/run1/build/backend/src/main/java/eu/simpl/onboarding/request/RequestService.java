package eu.simpl.onboarding.request;

import eu.simpl.onboarding.api.Bodies.CommentBody;
import eu.simpl.onboarding.api.Bodies.CreateRequestBody;
import eu.simpl.onboarding.api.Bodies.IdentityAttributeBody;
import eu.simpl.onboarding.api.Bodies.RejectBody;
import eu.simpl.onboarding.api.Bodies.UpdateRequestBody;
import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.common.ProblemType;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.CredentialIdPolicy;
import eu.simpl.onboarding.domain.ExpiryPolicy;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.PlainText;
import eu.simpl.onboarding.domain.RequestStateMachine;
import eu.simpl.onboarding.domain.RequestStateMachine.Action;
import eu.simpl.onboarding.domain.RequestStateMachine.Transition;
import eu.simpl.onboarding.domain.RuleDefinition;
import eu.simpl.onboarding.domain.RuleExecutionStatus;
import eu.simpl.onboarding.evaluation.EvaluationService;
import eu.simpl.onboarding.integration.KeycloakAdminClient;
import eu.simpl.onboarding.integration.SecurityAttributesClient;
import eu.simpl.onboarding.integration.UsersRolesClient;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.persistence.CommentEntity;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RequestRepository;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.simpl.onboarding.persistence.TemplateEntity;
import eu.simpl.onboarding.persistence.TemplateRepository;
import eu.simpl.onboarding.persistence.ValidationRuleEntity;
import eu.simpl.onboarding.persistence.ValidationRuleRepository;
import eu.simpl.onboarding.security.CurrentUser;
import eu.simpl.onboarding.security.Roles;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Use cases of the onboarding request aggregate (decisions D6 to D18). */
@Service
public class RequestService {

    private final RequestRepository requests;
    private final TemplateRepository templates;
    private final ValidationRuleRepository rules;
    private final RequestAccess access;
    private final RequestMapper mapper;
    private final StatusChanger statusChanger;
    private final ApprovalService approvals;
    private final EvaluationService evaluations;
    private final KeycloakAdminClient keycloak;
    private final UsersRolesClient usersRoles;
    private final SecurityAttributesClient securityAttributes;
    private final BusinessLog businessLog;
    private final OnboardingProperties properties;
    private final JsonMapper json;
    private final TransactionTemplate tx;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public RequestService(
            RequestRepository requests,
            TemplateRepository templates,
            ValidationRuleRepository rules,
            RequestAccess access,
            RequestMapper mapper,
            StatusChanger statusChanger,
            ApprovalService approvals,
            EvaluationService evaluations,
            KeycloakAdminClient keycloak,
            UsersRolesClient usersRoles,
            SecurityAttributesClient securityAttributes,
            BusinessLog businessLog,
            OnboardingProperties properties,
            JsonMapper json,
            TransactionTemplate tx,
            Clock clock) {
        this.requests = requests;
        this.templates = templates;
        this.rules = rules;
        this.access = access;
        this.mapper = mapper;
        this.statusChanger = statusChanger;
        this.approvals = approvals;
        this.evaluations = evaluations;
        this.keycloak = keycloak;
        this.usersRoles = usersRoles;
        this.securityAttributes = securityAttributes;
        this.businessLog = businessLog;
        this.properties = properties;
        this.json = json;
        this.tx = tx;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- create (D14, D15)

    /**
     * Creates a request for the caller (POST /tier1/v2/onboardingRequests).
     *
     * @param body the body
     * @param user the caller
     * @return the created request
     */
    public RequestDto create(CreateRequestBody body, CurrentUser user) {
        if (usersRoles.hasPendingRoleRequest(user.sub())) {
            throw ApiException.forbidden("A role request of the caller is pending");
        }
        String organization = body.organization().trim();
        if (organization.isEmpty()) {
            throw ApiException.invalid("'organization' must not be blank");
        }
        ParticipantType type = ParticipantType.fromValue(body.participantType().value())
                .orElseThrow(() -> ApiException.invalid("'participantType.value' is not a known participant type"));
        UUID id;
        try {
            id = tx.execute(status -> save(organization, body.contactEmail().trim(), type, user));
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, Messages.DUPLICATE_ORGANISATION);
        }
        if (!user.has(Roles.APPLICANT)) {
            try {
                keycloak.assignRealmRole(user.sub(), Roles.APPLICANT);
            } catch (ApiException e) {
                tx.executeWithoutResult(status -> requests.deleteById(id));
                throw new ApiException(
                        ProblemType.DEPENDENCY_UNAVAILABLE, "The APPLICANT role could not be assigned", e);
            }
        }
        return tx.execute(status -> mapper.toDto(access.loadAny(id)));
    }

    private UUID save(String organization, String contactEmail, ParticipantType type, CurrentUser user) {
        TemplateEntity template = templates
                .findByParticipantType(type)
                .orElseThrow(() -> ApiException.invalid(Messages.NO_TEMPLATE_FOR_TYPE));
        if (requests.existsByOwnerSubAndOrganizationKey(user.sub(), RequestEntity.organizationKey(organization))) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, Messages.DUPLICATE_ORGANISATION);
        }
        if (requests.countByOwnerSub(user.sub()) >= properties.maxRequestsPerApplicant()) {
            throw new ApiException(
                    ProblemType.LIMIT_REACHED,
                    "An applicant may hold at most " + properties.maxRequestsPerApplicant() + " onboarding requests");
        }
        Instant now = clock.instant();
        RequestEntity request = new RequestEntity(UUID.randomUUID(), user.sub(), now);
        request.setApplicant(user.username(), user.firstName(), user.lastName(), user.email(), user.authProvider());
        request.setOrganization(organization);
        request.setContactEmail(contactEmail);
        request.setParticipantType(type);
        request.setTemplateId(template.getId());
        request.setExpirationTimeframe(template.getExpirationTimeframe());
        request.setExpirationUnit(template.getExpirationUnit());
        request.replaceIdentityAttributes(template.getIdentityAttributes());
        Map<UUID, UUID> documentBySlot = new HashMap<>();
        for (DocumentTemplateEntity slot : template.getDocumentTemplates()) {
            DocumentEntity document = new DocumentEntity(
                    UUID.randomUUID(), request, request.getDocuments().size(), now);
            document.describe(slot.getId(), slot.getName(), slot.getDescription(), slot.isMandatory(), slot.getType());
            document.mimeType(
                    slot.getMimeType().getId(),
                    slot.getMimeType().getValue(),
                    slot.getMimeType().getDescription());
            request.getDocuments().add(document);
            documentBySlot.put(slot.getId(), document.getId());
        }
        for (ValidationRuleEntity rule : rules.findByTemplateId(template.getId())) {
            if (rule.isApplicableAt(now)) {
                UUID documentId = linkedDocument(rule, documentBySlot);
                int executionPosition = request.getExecutions().size();
                request.getExecutions()
                        .add(new RuleExecutionEntity(UUID.randomUUID(), request, rule, documentId, executionPosition));
            }
        }
        requests.saveAndFlush(request);
        businessLog
                .entry(BusinessLog.CREATED, BusinessLog.Actor.user(user.username()))
                .request(StatusChanger.facts(request))
                .status(null, OnboardingStatus.IN_PROGRESS.name())
                .log();
        return request.getId();
    }

    private UUID linkedDocument(ValidationRuleEntity rule, Map<UUID, UUID> documentBySlot) {
        RuleDefinition definition = json.readValue(rule.getDefinition(), RuleDefinition.class);
        for (UUID slot : definition.documentTemplateIds()) {
            UUID documentId = documentBySlot.get(slot);
            if (documentId != null) {
                return documentId;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- read

    public RequestDto get(UUID id, CurrentUser user) {
        return tx.execute(status -> mapper.toDto(access.load(id, user)));
    }

    // ---------------------------------------------------------------- update (D6, D12, D18)

    /**
     * PATCH of a request: the NOTARY sets the expiration timeframe; the owner or the NOTARY sets credentialId.
     *
     * @param id the request id
     * @param body the body
     * @param user the caller
     * @return the request
     */
    public RequestDto update(UUID id, UpdateRequestBody body, CurrentUser user) {
        boolean expiration = body.expirationTimeframe() != null || body.expirationTimeframeTimeUnit() != null;
        boolean credential = body.credentialId() != null;
        checkUpdateBody(body, user, expiration, credential);
        return tx.execute(status -> {
            RequestEntity request = access.load(id, user);
            if (expiration) {
                requireAllowed(request, Action.NOTARY_SET_EXPIRATION);
            }
            if (credential) {
                requireAllowed(request, Action.SET_CREDENTIAL_ID);
            }
            if (expiration) {
                request.setExpirationTimeframe(body.expirationTimeframe().intValue());
                request.setExpirationUnit(body.expirationTimeframeTimeUnit());
            }
            if (credential) {
                request.setCredentialId(body.credentialId());
            }
            request.touch(clock.instant());
            requests.flush();
            return mapper.toDto(request);
        });
    }

    private static void checkUpdateBody(
            UpdateRequestBody body, CurrentUser user, boolean expiration, boolean credential) {
        if (!expiration && !credential) {
            throw ApiException.invalid("The body sets no property");
        }
        if (expiration) {
            checkExpiration(body, user);
        }
        if (credential && !CredentialIdPolicy.isValid(body.credentialId())) {
            throw ApiException.invalid("'credentialId' must be a base58btc value of 48 bytes");
        }
    }

    private static void checkExpiration(UpdateRequestBody body, CurrentUser user) {
        if (!user.isNotary()) {
            throw ApiException.invalid("Only the NOTARY may change the expiration timeframe");
        }
        if (body.expirationTimeframe() == null
                || body.expirationTimeframeTimeUnit() == null
                || !ExpiryPolicy.isValidTimeframe(body.expirationTimeframe())) {
            throw ApiException.invalid(
                    "'expirationTimeframe' must be 1 to 1000 and 'expirationTimeframeTimeUnit' must be given");
        }
    }

    private static void requireAllowed(RequestEntity request, Action action) {
        if (!RequestStateMachine.allows(request.getStatus(), action)) {
            throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
        }
    }

    // ---------------------------------------------------------------- delete (D13)

    public void delete(UUID id, CurrentUser user) {
        tx.executeWithoutResult(status -> {
            RequestEntity request = access.load(id, user);
            Action action = user.isNotary() ? Action.NOTARY_DELETE : Action.APPLICANT_DELETE;
            if (!RequestStateMachine.allows(request.getStatus(), action)) {
                throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
            }
            remove(request, BusinessLog.Actor.user(user.username()));
        });
    }

    /** Deletes a request with everything it holds and writes the business log; inside a transaction. */
    public void remove(RequestEntity request, BusinessLog.Actor actor) {
        businessLog
                .entry(BusinessLog.DELETED, actor)
                .request(StatusChanger.facts(request))
                .status(request.getStatus().name(), null)
                .log();
        requests.delete(request);
        requests.flush();
    }

    // ---------------------------------------------------------------- submit (D7, D8, D15)

    public RequestDto submit(UUID id, CurrentUser user) {
        RequestDto result = tx.execute(status -> {
            RequestEntity request = access.loadOwned(id, user);
            statusChanger.check(request, Transition.SUBMIT_TO_EVALUATION);
            if (request.getSubmitCount() >= properties.maxSubmissionsPerRequest()) {
                throw new ApiException(
                        ProblemType.LIMIT_REACHED,
                        "A request may be submitted at most " + properties.maxSubmissionsPerRequest() + " times");
            }
            boolean missing = request.getDocuments().stream().anyMatch(d -> d.isMandatory() && !d.hasContent());
            if (missing) {
                throw ApiException.precondition(Messages.MISSING_MANDATORY_DOCUMENTS);
            }
            request.countSubmit();
            Instant now = clock.instant();
            boolean toRun = false;
            for (RuleExecutionEntity execution : request.getExecutions()) {
                if (execution.getStatus() != RuleExecutionStatus.SUCCESS) {
                    execution.start(now);
                    toRun = true;
                }
            }
            BusinessLog.Actor actor = BusinessLog.Actor.user(user.username());
            if (toRun) {
                statusChanger.apply(request, Transition.SUBMIT_TO_EVALUATION, actor);
                evaluations.startAfterCommit(request.getId());
            } else {
                statusChanger.apply(request, Transition.SUBMIT_TO_REVIEW, actor);
            }
            requests.flush();
            return mapper.toDto(request);
        });
        return result;
    }

    // ---------------------------------------------------------------- NOTARY decisions (D7, D17)

    public RequestDto requestRevision(UUID id, CurrentUser user) {
        return tx.execute(status -> {
            RequestEntity request = access.loadAny(id);
            statusChanger.apply(request, Transition.REQUEST_REVISION, BusinessLog.Actor.user(user.username()));
            requests.flush();
            return mapper.toDto(request);
        });
    }

    public RequestDto reject(UUID id, RejectBody body, CurrentUser user) {
        String cause = body.rejectionCause().trim();
        if (cause.isEmpty() || !PlainText.isPlainText(cause)) {
            throw ApiException.invalid("'rejectionCause' must be 1 to 255 characters of plain text");
        }
        return tx.execute(status -> {
            RequestEntity request = access.loadAny(id);
            statusChanger.check(request, Transition.REJECT);
            request.setRejectionCause(cause);
            statusChanger.apply(request, Transition.REJECT, BusinessLog.Actor.user(user.username()));
            requests.flush();
            return mapper.toDto(request);
        });
    }

    public RequestDto approve(UUID id, CurrentUser user) {
        approvals.approve(id, BusinessLog.Actor.user(user.username()));
        return tx.execute(status -> mapper.toDto(access.loadAny(id)));
    }

    /** POST .../evaluateFaultRules: re-runs only FAULT executions (decision D7). */
    public void evaluateFaultRules(UUID id, CurrentUser user) {
        tx.executeWithoutResult(status -> {
            RequestEntity request = access.loadAny(id);
            statusChanger.check(request, Transition.RETRY_FAULT_RULES);
            List<RuleExecutionEntity> faults = request.getExecutions().stream()
                    .filter(e -> e.getStatus() == RuleExecutionStatus.FAULT)
                    .toList();
            if (faults.isEmpty()) {
                throw ApiException.precondition(Messages.NO_FAULT_EXECUTIONS);
            }
            Instant now = clock.instant();
            faults.forEach(e -> e.start(now));
            statusChanger.apply(request, Transition.RETRY_FAULT_RULES, BusinessLog.Actor.user(user.username()));
            requests.flush();
            evaluations.startAfterCommit(request.getId());
        });
    }

    // ---------------------------------------------------------------- comments (D10, D25)

    public RequestDto addComment(UUID id, CommentBody body, CurrentUser user) {
        String content = body.content();
        if (!PlainText.hasText(content) || !PlainText.isPlainText(content)) {
            throw ApiException.invalid("'content' must be plain text with at least one visible character");
        }
        return tx.execute(status -> {
            RequestEntity request = access.load(id, user);
            Action action = user.isNotary() ? Action.NOTARY_COMMENT : Action.APPLICANT_COMMENT;
            if (!RequestStateMachine.allows(request.getStatus(), action)) {
                throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
            }
            Instant now = clock.instant();
            request.getComments()
                    .addFirst(new CommentEntity(UUID.randomUUID(), request, user.username(), content, now));
            request.touch(now);
            requests.flush();
            return mapper.toDto(request);
        });
    }

    // ---------------------------------------------------------------- identity attributes (D17)

    public List<IdentityAttributeDto> identityAttributes(UUID id) {
        return tx.execute(status -> access.loadAny(id).getIdentityAttributes().stream()
                .map(IdentityAttributeDto::new)
                .toList());
    }

    public void replaceIdentityAttributes(UUID id, List<IdentityAttributeBody> body, CurrentUser user) {
        List<String> codes = distinctCodes(body);
        tx.executeWithoutResult(status -> {
            RequestEntity request = access.loadAny(id);
            if (!RequestStateMachine.allows(request.getStatus(), Action.NOTARY_SET_IDENTITY_ATTRIBUTES)) {
                throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
            }
        });
        checkCatalogue(codes);
        tx.executeWithoutResult(status -> {
            RequestEntity request = access.loadAny(id);
            if (!RequestStateMachine.allows(request.getStatus(), Action.NOTARY_SET_IDENTITY_ATTRIBUTES)) {
                throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
            }
            request.replaceIdentityAttributes(codes);
            request.touch(clock.instant());
            businessLog
                    .entry(BusinessLog.IDENTITY_ATTRIBUTES_CHANGED, BusinessLog.Actor.user(user.username()))
                    .request(StatusChanger.facts(request))
                    .with("identityAttributes", String.join(",", codes))
                    .log();
        });
    }

    /** Removes duplicates and keeps the order of the body. */
    public static List<String> distinctCodes(List<IdentityAttributeBody> body) {
        if (body.size() > 100) {
            throw ApiException.invalid("At most 100 identity attributes are allowed");
        }
        Set<String> codes = new LinkedHashSet<>();
        for (IdentityAttributeBody attribute : body) {
            codes.add(attribute.code().trim());
        }
        return new ArrayList<>(codes);
    }

    /** Every code must exist in the Security Attributes Provider catalogue (decision D17), else 400. */
    public void checkCatalogue(List<String> codes) {
        if (codes.isEmpty()) {
            return;
        }
        Set<String> catalogue = securityAttributes.catalogueCodes();
        List<String> unknown =
                codes.stream().filter(c -> !catalogue.contains(c)).toList();
        if (!unknown.isEmpty()) {
            throw ApiException.invalid("Unknown identity attribute codes: " + String.join(", ", unknown));
        }
    }
}
