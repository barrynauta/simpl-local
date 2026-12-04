package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.DocumentDto;
import eu.simpl.onboarding.api.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.client.ExternalClients.Tier1AuthClient;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.Checks;
import eu.simpl.onboarding.domain.Enums.AuthProvider;
import eu.simpl.onboarding.domain.Enums.DocumentType;
import eu.simpl.onboarding.domain.ReferenceData;
import eu.simpl.onboarding.domain.StateMachine.Action;
import eu.simpl.onboarding.eidas.EidasDocuments;
import eu.simpl.onboarding.persistence.DocumentContentEntity;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Body;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

/** Document slots of a request: upload, delete content, additional documents, eIDAS fetch and read (D10, D11). */
@Service
public class DocumentService {

    static final String ONLY_EIDAS_SESSION = "Only users authenticated via eIDAS can upload this document";
    static final String ONLY_EIDAS_DOCUMENT = "This operation is allowed only on a document of type eIDAS";
    static final String EIDAS_READ_BEFORE_FETCH =
            "eIDAS attributes are available only after the upload of an eIDAS document";
    static final String EIDAS_READ_WRONG_TYPE = "eIDAS attributes are available only on documents of type eIDAS";
    static final String DOCUMENT_NOT_FOUND = "Document not found";
    private static final Set<String> UPLOAD_READ_ONLY = Set.of("documentTemplate", "mimeType", "description",
            "filesize", "hasContent", "mandatory", "ruleExecutions", "type", "creationTimestamp", "updateTimestamp");
    private static final Set<String> ADDITIONAL_READ_ONLY = Set.of("id", "documentTemplate", "filename", "filesize",
            "hasContent", "mandatory", "content", "ruleExecutions", "type", "creationTimestamp", "updateTimestamp");

    private final RequestService requestService;
    private final Repositories.Requests requests;
    private final Repositories.Documents documents;
    private final Repositories.DocumentContents contents;
    private final Repositories.Executions executions;
    private final Repositories.MimeTypes mimeTypes;
    private final Tier1AuthClient tier1;
    private final EidasDocuments eidas;
    private final Views views;
    private final OnboardingProperties props;
    private final TransactionTemplate tx;

    public DocumentService(RequestService requestService, Repositories.Requests requests,
                           Repositories.Documents documents, Repositories.DocumentContents contents,
                           Repositories.Executions executions, Repositories.MimeTypes mimeTypes,
                           Tier1AuthClient tier1, EidasDocuments eidas, Views views, OnboardingProperties props,
                           TransactionTemplate tx) {
        this.requestService = requestService;
        this.requests = requests;
        this.documents = documents;
        this.contents = contents;
        this.executions = executions;
        this.mimeTypes = mimeTypes;
        this.tier1 = tier1;
        this.eidas = eidas;
        this.views = views;
        this.props = props;
        this.tx = tx;
    }

    /** The decoded upload, checked for size (413) and base64 (400) while the body is read. */
    record Upload(UUID slotId, String filename, byte[] content) {
    }

    Upload parseUpload(JsonNode json) {
        Body body = Body.object(json).allow(Set.of("id", "filename", "content"), UPLOAD_READ_ONLY);
        UUID slot = body.uuid("id", true);
        String filename = body.str("filename", true, 1, 255);
        if (!Body.isPlainText(filename) || filename.isBlank()) {
            throw ApiException.invalid("Property 'filename' must be a plain, non-blank file name");
        }
        String content = body.str("content", true, 0, Integer.MAX_VALUE);
        long approx = (long) content.length() * 3 / 4;
        if (approx > props.maxDocumentBytes() + 3) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The document is larger than "
                    + props.maxDocumentBytes() + " bytes");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(content);
        } catch (IllegalArgumentException e) {
            throw ApiException.invalid("Property 'content' must be valid base64");
        }
        if (bytes.length > props.maxDocumentBytes()) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The document is larger than "
                    + props.maxDocumentBytes() + " bytes");
        }
        if (bytes.length == 0) {
            throw ApiException.invalid("The document must not be empty");
        }
        return new Upload(slot, filename, bytes);
    }

    /** PATCH .../documents (D10, D11, D54, D61). */
    @Transactional
    public RequestDto upload(String id, JsonNode json, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        Upload up = parseUpload(json);
        RequestEntity r = requestService.load(requestId, caller);
        DocumentEntity d = documents.findByIdAndRequestId(up.slotId(), r.getId())
                .orElseThrow(() -> ApiException.invalid("Property 'id' names no document of this request"));
        RequestService.require(Action.UPLOAD_DOCUMENT, r);
        if (DocumentType.EIDAS.name().equals(d.getType())) {
            throw ApiException.invalid("An eIDAS document is fetched, not uploaded");
        }
        MimeTypeEntity mime = mimeTypes.findById(d.getMimeTypeId()).orElse(null);
        if (!Checks.signatureMatches(mime == null ? null : mime.getValue(), up.content())) {
            throw ApiException.invalid("The content does not match the document's MIME type");
        }
        store(d, up.filename(), up.content(), null);
        return views.request(requests.findById(r.getId()).orElseThrow());
    }

    /** DELETE .../documents/{documentId}: removes the content and file name; the slot stays (D10). */
    @Transactional
    public void deleteContent(String id, String documentId, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        UUID docId = Body.parseUuid(documentId, "documentId");
        RequestEntity r = requestService.load(requestId, caller);
        DocumentEntity d = documents.findByIdAndRequestId(docId, r.getId())
                .orElseThrow(() -> ApiException.notFound(DOCUMENT_NOT_FOUND));
        RequestService.require(Action.DELETE_DOCUMENT, r);
        contents.findById(d.getId()).ifPresent(contents::delete);
        Instant now = MimeTypeService.now();
        d.setFilename(null);
        d.setFilesize(null);
        d.setEidasVerified(null);
        d.setUpdatedAt(now);
        documents.save(d);
        executions.resetForDocument(r.getId(), d.getId().toString());
        requests.touch(r.getId(), now);
    }

    /** POST .../documents by the NOTARY (D10, D11, D61). */
    @Transactional
    public RequestDto requestAdditional(String id, JsonNode json, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        Body body = Body.object(json).allow(Set.of("description", "mimeType"), ADDITIONAL_READ_ONLY);
        String description = body.plainText("description", true, 1, 255);
        if (description.isBlank()) {
            throw ApiException.invalid("Property 'description' must not be blank");
        }
        Body mimeRef = body.child("mimeType", true).allow(Set.of("id"), Set.of("value"));
        UUID mimeId = mimeRef.uuid("id", true);
        MimeTypeEntity mime = mimeTypes.findById(mimeId)
                .orElseThrow(() -> ApiException.invalid("Unknown MIME type id " + mimeId));
        RequestEntity r = requestService.load(requestId, caller);
        RequestService.require(Action.REQUEST_ADDITIONAL_DOCUMENT, r);
        Instant now = MimeTypeService.now();
        DocumentEntity d = new DocumentEntity();
        d.setId(UUID.randomUUID());
        d.setRequestId(r.getId());
        d.setPosition(documents.maxPosition(r.getId()) + 1);
        d.setDescription(description);
        d.setMimeTypeId(mime.getId());
        d.setMandatory(true);
        d.setType(DocumentType.UPLOAD.name());
        d.setRequestedByNotary(true);
        d.setCreatedAt(now);
        d.setUpdatedAt(now);
        documents.save(d);
        requests.touch(r.getId(), now);
        documents.flush();
        return views.request(requests.findById(r.getId()).orElseThrow());
    }

    @Transactional(readOnly = true)
    public DocumentDto get(String id, String documentId, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        UUID docId = Body.parseUuid(documentId, "documentId");
        RequestEntity r = requestService.load(requestId, caller);
        DocumentEntity d = documents.findByIdAndRequestId(docId, r.getId())
                .orElseThrow(() -> ApiException.notFound(DOCUMENT_NOT_FOUND));
        String content = contents.findById(d.getId()).map(c -> Base64.getEncoder().encodeToString(c.getContent()))
                .orElse(null);
        MimeTypeEntity mime = mimeTypes.findById(d.getMimeTypeId()).orElse(null);
        var execs = views.executionsByDocument(executions.findByRequestIdOrderByPositionAsc(r.getId()))
                .getOrDefault(d.getId(), List.of());
        return views.document(d, mime, execs, content);
    }

    /** POST .../documents/{documentId}/eidasAttributes (D10, D18, D69). The Tier 1 call runs outside a transaction. */
    public void fetchEidas(String id, String documentId, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        UUID docId = Body.parseUuid(documentId, "documentId");
        tx.executeWithoutResult(s -> checkFetch(requestId, docId, caller));
        byte[] document = tier1.eidasDocument(caller.sub());
        if (eidas.parse(document).isEmpty()) {
            throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE,
                    "The eIDAS document of the Tier 1 authentication provider is not usable");
        }
        boolean verified = eidas.verify(document);
        tx.executeWithoutResult(s -> {
            DocumentEntity d = checkFetch(requestId, docId, caller);
            store(d, "eidas-document.json", document, verified);
        });
    }

    private DocumentEntity checkFetch(UUID requestId, UUID docId, Caller caller) {
        RequestEntity r = requestService.load(requestId, caller);
        DocumentEntity d = documents.findByIdAndRequestId(docId, r.getId())
                .orElseThrow(() -> ApiException.notFound(DOCUMENT_NOT_FOUND));
        RequestService.require(Action.FETCH_EIDAS, r);
        if (caller.authProvider() != AuthProvider.EIDAS) {
            throw new ApiException(ProblemType.AUTHENTICATION_METHOD_NOT_ALLOWED, ONLY_EIDAS_SESSION);
        }
        if (!DocumentType.EIDAS.name().equals(d.getType())) {
            throw ApiException.precondition(ONLY_EIDAS_DOCUMENT);
        }
        return d;
    }

    /** GET .../documents/{documentId}/eidasAttributes (D53). */
    @Transactional(readOnly = true)
    public List<EidasAttributeDto> eidasAttributes(String id, String documentId, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        UUID docId = Body.parseUuid(documentId, "documentId");
        RequestEntity r = requestService.load(requestId, caller);
        DocumentEntity d = documents.findByIdAndRequestId(docId, r.getId())
                .orElseThrow(() -> ApiException.notFound(DOCUMENT_NOT_FOUND));
        if (!DocumentType.EIDAS.name().equals(d.getType())) {
            throw ApiException.precondition(EIDAS_READ_WRONG_TYPE);
        }
        byte[] content = contents.findById(d.getId()).map(DocumentContentEntity::getContent).orElse(null);
        if (content == null) {
            throw ApiException.precondition(EIDAS_READ_BEFORE_FETCH);
        }
        List<EidasAttributeDto> out = new ArrayList<>();
        eidas.parse(content).ifPresent(p -> p.attributes().forEach(a -> {
            var known = a.uri() != null ? ReferenceData.eidasAttributeByUri(a.uri()) : java.util.Optional
                    .<ReferenceData.EidasAttribute>empty();
            known.ifPresent(k -> out.add(Views.eidasAttribute(k, a.value())));
        }));
        return out;
    }

    /** Stores new content in the slot and resets the slot's executions (D10). Additive: no optimistic lock (D61). */
    private void store(DocumentEntity d, String filename, byte[] content, Boolean eidasVerified) {
        Instant now = MimeTypeService.now();
        DocumentContentEntity c = contents.findById(d.getId()).orElseGet(DocumentContentEntity::new);
        c.setDocumentId(d.getId());
        c.setContent(content);
        contents.save(c);
        d.setFilename(filename);
        d.setFilesize((long) content.length);
        d.setEidasVerified(eidasVerified);
        d.setUpdatedAt(now);
        documents.save(d);
        executions.resetForDocument(d.getRequestId(), d.getId().toString());
        requests.touch(d.getRequestId(), now);
        documents.flush();
    }
}
