package eu.simpl.onboarding.service;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.AuthProvider;
import eu.simpl.onboarding.domain.Base58;
import eu.simpl.onboarding.domain.ContentSignature;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.ExpirationTimeUnit;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.domain.StatusPolicy;
import eu.simpl.onboarding.eidas.EidasCatalogue;
import eu.simpl.onboarding.eidas.EidasDocument;
import eu.simpl.onboarding.eidas.EidasVerifier;
import eu.simpl.onboarding.integration.Dependencies;
import eu.simpl.onboarding.integration.KeycloakAdmin;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.store.Db;
import eu.simpl.onboarding.store.MimeTypeStore.MimeTypeRow;
import eu.simpl.onboarding.store.RequestStore;
import eu.simpl.onboarding.store.RequestStore.CommentRow;
import eu.simpl.onboarding.store.RequestStore.DocumentRow;
import eu.simpl.onboarding.store.RequestStore.RequestRow;
import eu.simpl.onboarding.store.RequestStore.SearchFilter;
import eu.simpl.onboarding.store.RequestStore.SnapshotRule;
import eu.simpl.onboarding.store.RuleStore;
import eu.simpl.onboarding.store.RuleStore.RuleRow;
import eu.simpl.onboarding.store.TemplateStore;
import eu.simpl.onboarding.store.TemplateStore.DocTemplateRow;
import eu.simpl.onboarding.store.TemplateStore.TemplateRow;
import eu.simpl.onboarding.web.Access;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.JsonBody;
import eu.simpl.onboarding.web.Params;
import eu.simpl.onboarding.web.ProblemType;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Onboarding requests: create, read, search, update, delete, documents, comments, identity attributes, eIDAS. */
@Service
public class RequestService {

    private static final Logger LOG = LoggerFactory.getLogger(RequestService.class);
    static final String DUPLICATE_ORGANIZATION =
            "It is not possible to create multiple onboarding requests with the same organisation name";
    public static final Map<String, String> SORT = Map.of(
            "id",
            "id",
            "creationTimestamp",
            "created_at",
            "updateTimestamp",
            "updated_at",
            "lastStatusUpdateTimestamp",
            "last_status_update_at",
            "organization",
            "organization_key",
            "status",
            "status",
            "email",
            "owner_email",
            "contactEmail",
            "contact_email");

    private final RequestStore store;
    private final TemplateStore templates;
    private final RuleStore rules;
    private final MimeTypeService mimeTypes;
    private final RequestAccess access;
    private final RequestViews views;
    private final Dependencies dependencies;
    private final KeycloakAdmin keycloak;
    private final EidasVerifier verifier;
    private final BusinessLog log;
    private final TransactionTemplate tx;
    private final OnboardingProperties props;

    public RequestService(
            RequestStore store,
            TemplateStore templates,
            RuleStore rules,
            MimeTypeService mimeTypes,
            RequestAccess access,
            RequestViews views,
            Dependencies dependencies,
            KeycloakAdmin keycloak,
            EidasVerifier verifier,
            BusinessLog log,
            TransactionTemplate tx,
            OnboardingProperties props) {
        this.store = store;
        this.templates = templates;
        this.rules = rules;
        this.mimeTypes = mimeTypes;
        this.access = access;
        this.views = views;
        this.dependencies = dependencies;
        this.keycloak = keycloak;
        this.verifier = verifier;
        this.log = log;
        this.tx = tx;
        this.props = props;
    }

    public static BusinessLog.RequestFacts facts(RequestRow r) {
        return new BusinessLog.RequestFacts(
                r.id(), r.organization(), r.participantType().name(), r.createdAt(), r.ownerSub(), r.participantId());
    }

    // Create (D14, D15)

    /** The parsed creation body. */
    record CreateInput(String organization, String contactEmail, ParticipantType participantType) {}

    public Obj create(Caller caller, byte[] body) {
        CreateInput input = parseCreate(body);
        TemplateRow template = templates
                .findByType(input.participantType())
                .orElseThrow(() -> ApiException.invalid("No onboarding procedure template exists for participant type "
                        + input.participantType().name()));
        if (dependencies.hasPendingRoleRequest(caller.sub())) {
            throw new ApiException(ProblemType.ACCESS_DENIED, "The user has a pending role request");
        }
        RequestRow created = tx.execute(status -> insertRequest(caller, input, template));
        if (!caller.has(Access.APPLICANT)) {
            try {
                keycloak.grantApplicantRole(caller.sub());
            } catch (ApiException e) {
                tx.executeWithoutResult(status -> store.delete(created.id()));
                LOG.warn("APPLICANT role assignment failed; request {} removed again", created.id());
                throw new ApiException(
                        ProblemType.DEPENDENCY_UNAVAILABLE, "The APPLICANT role could not be assigned", e);
            }
        }
        log.requestCreated(BusinessLog.Actor.user(caller.username()), facts(created));
        return views.one(store.find(created.id()).orElseThrow());
    }

    private CreateInput parseCreate(byte[] body) {
        JsonBody json = JsonBody.object(body)
                .only(
                        "id",
                        "participantType",
                        "onboardingProcedureTemplate",
                        "applicant",
                        "organization",
                        "contactEmail");
        json.object("applicant").ifPresent(a -> {
            List<String> refused = new ArrayList<>();
            if (a.has("username")) {
                refused.add("applicant.username");
            }
            if (a.has("password")) {
                refused.add("applicant.password");
            }
            if (!refused.isEmpty()) {
                throw ApiException.invalid("Properties not allowed: " + String.join(", ", refused));
            }
            a.only("firstName", "lastName", "email");
        });
        json.object("onboardingProcedureTemplate");
        JsonBody type = json.requiredObject("participantType").only("id", "label", "value");
        type.uuid("id");
        type.string("label", 0, 255);
        ParticipantType participantType = type.requiredEnum("value", ParticipantType.class);
        String organization = json.pattern("organization", 1, 255, RuleService.NON_BLANK)
                .orElseThrow(() -> json.missing("organization"))
                .trim();
        String contactEmail = json.email("contactEmail", 255).orElseThrow(() -> json.missing("contactEmail"));
        return new CreateInput(organization, contactEmail, participantType);
    }

    private RequestRow insertRequest(Caller caller, CreateInput input, TemplateRow template) {
        String key = RequestStore.organizationKey(input.organization());
        if (store.organizationTaken(caller.sub(), key)) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, DUPLICATE_ORGANIZATION);
        }
        if (store.countOfOwner(caller.sub()) >= props.maxRequestsPerApplicant()) {
            throw new ApiException(
                    ProblemType.LIMIT_REACHED,
                    "An applicant can hold at most " + props.maxRequestsPerApplicant() + " onboarding requests");
        }
        Instant now = Db.now();
        RequestRow row = new RequestRow(
                UUID.randomUUID(),
                caller.sub(),
                caller.username(),
                caller.firstName(),
                caller.lastName(),
                caller.email(),
                input.organization(),
                input.contactEmail(),
                input.participantType(),
                template.id(),
                RequestStatus.IN_PROGRESS,
                null,
                template.expirationTimeframe(),
                template.expirationUnit(),
                null,
                null,
                0,
                now,
                now,
                now,
                0);
        try {
            store.insert(row, key);
        } catch (DuplicateKeyException e) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, DUPLICATE_ORGANIZATION);
        }
        Map<UUID, UUID> documentOfTemplate = new HashMap<>();
        int position = 0;
        for (DocTemplateRow d : templates.documents(template.id())) {
            UUID docId = UUID.randomUUID();
            documentOfTemplate.put(d.id(), docId);
            store.insertDocument(new DocumentRow(
                    docId,
                    row.id(),
                    position++,
                    d.id(),
                    d.name(),
                    d.description(),
                    d.createdAt(),
                    d.updatedAt(),
                    d.description(),
                    d.mandatory(),
                    d.mimeTypeId(),
                    d.mimeValue(),
                    d.mimeDescription(),
                    d.type(),
                    false,
                    null,
                    0,
                    null,
                    null,
                    now,
                    now));
        }
        store.replaceIdentityAttributes(row.id(), templates.identityAttributes(template.id()));
        snapshotRules(row.id(), template.id(), documentOfTemplate, now);
        return row;
    }

    /** D8: copies every active rule valid now, with its children, linked to the request's documents. */
    private void snapshotRules(UUID requestId, UUID templateId, Map<UUID, UUID> documentOfTemplate, Instant now) {
        List<RuleRow> all = rules.ofTemplate(templateId);
        Map<UUID, List<RuleRow>> byParent = new HashMap<>();
        all.forEach(r ->
                byParent.computeIfAbsent(r.parentId(), k -> new ArrayList<>()).add(r));
        for (RuleRow top : byParent.getOrDefault(null, List.of())) {
            boolean valid = top.active()
                    && !top.validSince().isAfter(now)
                    && (top.validTo() == null || now.isBefore(top.validTo()));
            if (valid) {
                copyRule(requestId, top, null, null, byParent, documentOfTemplate);
            }
        }
    }

    private void copyRule(
            UUID requestId,
            RuleRow rule,
            UUID parentId,
            UUID rootId,
            Map<UUID, List<RuleRow>> byParent,
            Map<UUID, UUID> documentOfTemplate) {
        UUID id = UUID.randomUUID();
        UUID root = rootId == null ? id : rootId;
        String attributeUri = rule.eidasAttributeId() == null
                ? null
                : EidasCatalogue.byId(rule.eidasAttributeId())
                        .map(EidasCatalogue.Attribute::uri)
                        .orElse(null);
        store.insertRule(new SnapshotRule(
                id,
                requestId,
                rule.id(),
                root,
                parentId,
                rule.position(),
                rule.type(),
                rule.name(),
                rule.description(),
                rule.required(),
                rule.forApproval(),
                rule.documentTemplateId() == null ? null : documentOfTemplate.get(rule.documentTemplateId()),
                rule.validationUri(),
                rule.strategy(),
                rule.personType(),
                attributeUri,
                rule.condition(),
                rule.eidasValue()));
        for (RuleRow child : byParent.getOrDefault(rule.id(), List.of())) {
            copyRule(requestId, child, id, root, byParent, documentOfTemplate);
        }
    }

    // Read and search

    public Obj get(Caller caller, UUID id) {
        return views.one(access.visible(caller, id));
    }

    public Obj search(Caller caller, Params.Page page, SearchFilter filter) {
        SearchFilter scoped = caller.isNotary()
                ? filter
                : new SearchFilter(
                        caller.sub(),
                        filter.status(),
                        filter.organization(),
                        filter.email(),
                        filter.creationFrom(),
                        filter.creationTo(),
                        filter.updateFrom(),
                        filter.updateTo(),
                        filter.lastStatusFrom(),
                        filter.lastStatusTo());
        long total = store.count(scoped);
        List<UUID> ids = store.search(scoped, page.orderBy(), page.size(), page.offset());
        Map<UUID, RequestRow> rows = new HashMap<>();
        store.findAll(ids).forEach(r -> rows.put(r.id(), r));
        List<RequestRow> ordered =
                ids.stream().map(rows::get).filter(java.util.Objects::nonNull).toList();
        List<Obj> content = views.many(ordered);
        return new Obj()
                .with("content", content)
                .with("page", Pages.metadata(page, total))
                .with("empty", content.isEmpty());
    }

    // Update (D6, D12, D18)

    public Obj update(Caller caller, UUID id, byte[] body) {
        JsonBody json =
                JsonBody.object(body).only("expirationTimeframe", "expirationTimeframeTimeUnit", "credentialId");
        Optional<Long> timeframe = json.integer("expirationTimeframe", 1, 1000);
        Optional<ExpirationTimeUnit> unit = json.enumValue("expirationTimeframeTimeUnit", ExpirationTimeUnit.class);
        Optional<String> credentialId = json.string("credentialId", 1, 255);
        if (credentialId.isPresent() && !Base58.isCredentialId(credentialId.get())) {
            throw ApiException.invalid("Property credentialId must be a base58btc encoding of 48 bytes");
        }
        boolean changesTimeframe = timeframe.isPresent() || unit.isPresent();
        if (changesTimeframe && !caller.isNotary()) {
            throw ApiException.invalid("Only the NOTARY can change the expiration timeframe");
        }
        return tx.execute(status -> {
            RequestRow r = access.lockVisible(caller, id);
            if (changesTimeframe && !StatusPolicy.notaryMaySetTimeframe(r.status())) {
                throw ApiException.operationNotPermitted();
            }
            if (credentialId.isPresent() && !StatusPolicy.mayStoreCredentialId(r.status())) {
                throw ApiException.operationNotPermitted();
            }
            if (!changesTimeframe && credentialId.isEmpty()) {
                return views.one(r);
            }
            store.updateFields(
                    r,
                    timeframe.map(Long::intValue).orElse(r.expirationTimeframe()),
                    unit.orElse(r.expirationUnit()),
                    credentialId.orElse(r.credentialId()),
                    Db.now());
            return views.one(store.find(id).orElseThrow());
        });
    }

    // Delete (D13)

    public void delete(Caller caller, UUID id) {
        RequestRow deleted = tx.execute(status -> {
            RequestRow r = access.lockVisible(caller, id);
            boolean asApplicant = RequestAccess.owns(caller, r) && caller.has(Access.APPLICANT);
            boolean allowed = asApplicant
                    ? StatusPolicy.applicantMayDelete(r.status())
                    : StatusPolicy.notaryMayDelete(r.status());
            if (asApplicant && !allowed && caller.isNotary()) {
                allowed = StatusPolicy.notaryMayDelete(r.status());
            }
            if (!allowed) {
                throw ApiException.operationNotPermitted();
            }
            store.delete(id);
            return r;
        });
        log.requestDeleted(BusinessLog.Actor.user(caller.username()), facts(deleted));
    }

    // Comments (D10, D25, D77)

    public Obj addComment(Caller caller, UUID id, byte[] body) {
        JsonBody json = JsonBody.object(body).only("id", "author", "content", "creationTimestamp", "updateTimestamp");
        json.uuid("id");
        json.string("author", 0, 255);
        json.dateTime("creationTimestamp");
        json.dateTime("updateTimestamp");
        String content =
                json.pattern("content", 1, 5000, TemplateService.PLAIN_TEXT).orElseThrow(() -> json.missing("content"));
        return tx.execute(status -> {
            RequestRow r = access.lockVisible(caller, id);
            boolean applicantMay = RequestAccess.owns(caller, r)
                    && caller.has(Access.APPLICANT)
                    && StatusPolicy.applicantMayEditContent(r.status());
            boolean notaryMay = caller.isNotary() && StatusPolicy.notaryMayComment(r.status());
            if (!applicantMay && !notaryMay) {
                throw ApiException.operationNotPermitted();
            }
            Instant now = Db.now();
            store.insertComment(new CommentRow(UUID.randomUUID(), id, caller.username(), content, now, now));
            store.touch(id, now);
            return views.one(store.find(id).orElseThrow());
        });
    }

    // Documents (D10, D11, D54, D61)

    public Obj requestAdditionalDocument(Caller caller, UUID id, byte[] body) {
        JsonBody json = JsonBody.object(body)
                .only(
                        "id",
                        "description",
                        "documentTemplate",
                        "mimeType",
                        "filename",
                        "filesize",
                        "hasContent",
                        "mandatory",
                        "content",
                        "ruleExecutions",
                        "type",
                        "creationTimestamp",
                        "updateTimestamp");
        String description = json.requiredString("description", 1, 255);
        JsonBody mime = json.requiredObject("mimeType").only("id", "value", "description");
        UUID mimeId = mime.requiredUuid("id");
        mime.string("value", 0, 255);
        mime.string("description", 0, 255);
        MimeTypeRow mimeType = mimeTypes.require(mimeId, "mimeType.id");
        return tx.execute(status -> {
            RequestRow r = access.lockAny(id);
            if (!StatusPolicy.notaryMayRequestDocument(r.status())) {
                throw ApiException.operationNotPermitted();
            }
            Instant now = Db.now();
            store.insertDocument(new DocumentRow(
                    UUID.randomUUID(),
                    id,
                    store.nextDocumentPosition(id),
                    null,
                    null,
                    null,
                    null,
                    null,
                    description,
                    true,
                    mimeType.id(),
                    mimeType.value(),
                    mimeType.description(),
                    DocumentType.UPLOAD,
                    true,
                    null,
                    0,
                    null,
                    null,
                    now,
                    now));
            store.touch(id, now);
            return views.one(store.find(id).orElseThrow());
        });
    }

    public Obj uploadDocument(Caller caller, UUID id, byte[] body) {
        JsonBody json = JsonBody.object(body)
                .only(
                        "id",
                        "documentTemplate",
                        "mimeType",
                        "description",
                        "filename",
                        "filesize",
                        "hasContent",
                        "mandatory",
                        "content",
                        "ruleExecutions",
                        "type",
                        "creationTimestamp",
                        "updateTimestamp");
        UUID slotId = json.requiredUuid("id");
        String filename = json.requiredString("filename", 1, 255);
        String encoded = json.requiredString("content", 4, Integer.MAX_VALUE);
        byte[] content = decode(encoded);
        if (content.length > props.maxDocumentBytes()) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The document is larger than 10 MiB");
        }
        RequestRow owned = access.owned(caller, id);
        DocumentRow slot = store.document(owned.id(), slotId)
                .orElseThrow(() -> ApiException.invalid("Property id names no document slot of this request"));
        if (slot.type() == DocumentType.EIDAS) {
            throw ApiException.invalid("A document of type eIDAS is fetched, not uploaded");
        }
        if (!ContentSignature.matches(slot.mimeValue(), content)) {
            throw ApiException.invalid("The document content does not match the MIME type " + slot.mimeValue());
        }
        return tx.execute(status -> {
            RequestRow r = access.lockOwned(caller, id);
            if (!StatusPolicy.applicantMayEditContent(r.status())) {
                throw ApiException.operationNotPermitted();
            }
            Instant now = Db.now();
            store.setContent(slotId, filename, content, sha256(content), null, now);
            store.resetExecutionsOfDocument(id, slotId);
            store.touch(id, now);
            return views.one(store.find(id).orElseThrow());
        });
    }

    private static byte[] decode(String encoded) {
        byte[] content;
        try {
            content = Base64.getDecoder().decode(encoded.strip());
        } catch (IllegalArgumentException e) {
            try {
                content = Base64.getMimeDecoder().decode(encoded);
                if (!Pattern.matches("^[A-Za-z0-9+/=\\s]*$", encoded)) {
                    throw ApiException.invalid("Property content must be base64");
                }
            } catch (IllegalArgumentException e2) {
                throw ApiException.invalid("Property content must be base64");
            }
        }
        if (content.length == 0) {
            throw ApiException.invalid("The document must not be empty");
        }
        return content;
    }

    public Obj getDocument(Caller caller, UUID id, UUID documentId) {
        RequestRow r = access.visible(caller, id);
        DocumentRow d =
                store.document(r.id(), documentId).orElseThrow(() -> ApiException.notFound("Document not found"));
        List<Obj> executions = views.executionsByDocument(List.of(id)).getOrDefault(documentId, List.of());
        return Views.document(d, executions, d.hasContent() ? store.content(documentId) : null);
    }

    public void deleteDocument(Caller caller, UUID id, UUID documentId) {
        tx.executeWithoutResult(status -> {
            RequestRow r = access.lockOwned(caller, id);
            store.document(id, documentId).orElseThrow(() -> ApiException.notFound("Document not found"));
            if (!StatusPolicy.applicantMayEditContent(r.status())) {
                throw ApiException.operationNotPermitted();
            }
            Instant now = Db.now();
            store.setContent(documentId, null, null, null, null, now);
            store.resetExecutionsOfDocument(id, documentId);
            store.touch(id, now);
        });
    }

    // eIDAS (D10, D18, D24, D53, D69)

    public List<Obj> eidasAttributes(Caller caller, UUID id, UUID documentId) {
        RequestRow r = access.visible(caller, id);
        DocumentRow d =
                store.document(r.id(), documentId).orElseThrow(() -> ApiException.notFound("Document not found"));
        if (d.type() != DocumentType.EIDAS) {
            throw ApiException.precondition("eIDAS attributes are available only on documents of type eIDAS");
        }
        byte[] raw = d.hasContent() ? store.content(documentId) : null;
        Optional<EidasDocument> doc = raw == null ? Optional.empty() : EidasDocument.parse(raw);
        if (doc.isEmpty()) {
            throw ApiException.precondition(
                    "eIDAS attributes are available only after the upload of an eIDAS document");
        }
        List<Obj> result = new ArrayList<>();
        for (EidasDocument.Value value : doc.get().attributes()) {
            Optional<EidasCatalogue.Attribute> known = value.uri() != null
                    ? EidasCatalogue.byUri(value.uri())
                    : EidasCatalogue.byFriendlyName(value.friendlyName());
            Obj view = known.map(Views::eidasAttribute)
                    .orElseGet(() -> new Obj().with("uri", value.uri()).with("friendlyName", value.friendlyName()));
            result.add(view.with("value", value.display()));
        }
        return result;
    }

    public void fetchEidasAttributes(Caller caller, UUID id, UUID documentId) {
        RequestRow r = access.owned(caller, id);
        DocumentRow d =
                store.document(r.id(), documentId).orElseThrow(() -> ApiException.notFound("Document not found"));
        if (!StatusPolicy.applicantMayEditContent(r.status())) {
            throw ApiException.operationNotPermitted();
        }
        if (!props.eidasEnabled()) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, TemplateService.FEATURE_DISABLED);
        }
        if (caller.authProvider() != AuthProvider.EIDAS) {
            throw new ApiException(
                    ProblemType.AUTHENTICATION_METHOD_NOT_ALLOWED,
                    "Only users authenticated via eIDAS can upload this document");
        }
        if (d.type() != DocumentType.EIDAS) {
            throw ApiException.precondition("This operation is allowed only on a document of type eIDAS");
        }
        byte[] raw = dependencies.fetchEidasDocument(caller.sub());
        if (EidasDocument.parse(raw).isEmpty()) {
            throw dependencies.tier1Unusable();
        }
        boolean verified = verifier.verify(raw);
        if (!verified) {
            LOG.warn("eIDAS document of request {} failed signature verification", id);
        }
        tx.executeWithoutResult(status -> {
            RequestRow locked = access.lockOwned(caller, id);
            if (!StatusPolicy.applicantMayEditContent(locked.status())) {
                throw ApiException.operationNotPermitted();
            }
            Instant now = Db.now();
            store.setContent(documentId, "eidas-document.json", raw, sha256(raw), verified, now);
            store.resetExecutionsOfDocument(id, documentId);
            store.touch(id, now);
        });
    }

    // Identity attributes (D17, D73)

    public List<Obj> identityAttributes(UUID id) {
        access.any(id);
        return Views.identityAttributes(store.identityAttributes(id));
    }

    public void replaceIdentityAttributes(Caller caller, UUID id, byte[] body) {
        List<String> codes = TemplateService.identityAttributeCodes(JsonBody.array(body, 100));
        dependencies.requireKnownIdentityAttributes(codes);
        tx.executeWithoutResult(status -> {
            RequestRow r = access.lockAny(id);
            if (!StatusPolicy.notaryMayReplaceIdentityAttributes(r.status())) {
                throw ApiException.operationNotPermitted();
            }
            store.replaceIdentityAttributes(id, codes);
            store.touch(id, Db.now());
        });
        log.identityAttributesChanged(BusinessLog.Actor.user(caller.username()), "onboardingRequest", id, codes.size());
    }

    public static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
