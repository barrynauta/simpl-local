package eu.simpl.onboarding.request;

import eu.simpl.onboarding.api.Bodies.AdditionalDocumentBody;
import eu.simpl.onboarding.api.Bodies.UploadBody;
import eu.simpl.onboarding.api.Dtos.DocumentDto;
import eu.simpl.onboarding.api.Dtos.EidasAttributeWithValueDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.common.ProblemType;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.AuthProvider;
import eu.simpl.onboarding.domain.ContentSignature;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.PlainText;
import eu.simpl.onboarding.domain.RequestStateMachine;
import eu.simpl.onboarding.domain.RequestStateMachine.Action;
import eu.simpl.onboarding.evaluation.EidasDocument;
import eu.simpl.onboarding.integration.Tier1AuthClient;
import eu.simpl.onboarding.persistence.DocumentContentEntity;
import eu.simpl.onboarding.persistence.DocumentContentRepository;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.MimeTypeRepository;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RequestRepository;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.simpl.onboarding.reference.EidasCatalogue;
import eu.simpl.onboarding.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Documents of a request: upload, delete content, additional document, read, eIDAS fetch (decisions D10, D11, D18). */
@Service
public class DocumentService {

    private final RequestRepository requests;
    private final DocumentContentRepository contents;
    private final MimeTypeRepository mimeTypes;
    private final RequestAccess access;
    private final RequestMapper mapper;
    private final Tier1AuthClient tier1Auth;
    private final EidasCatalogue catalogue;
    private final OnboardingProperties properties;
    private final JsonMapper json;
    private final TransactionTemplate tx;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public DocumentService(
            RequestRepository requests,
            DocumentContentRepository contents,
            MimeTypeRepository mimeTypes,
            RequestAccess access,
            RequestMapper mapper,
            Tier1AuthClient tier1Auth,
            EidasCatalogue catalogue,
            OnboardingProperties properties,
            JsonMapper json,
            TransactionTemplate tx,
            Clock clock) {
        this.requests = requests;
        this.contents = contents;
        this.mimeTypes = mimeTypes;
        this.access = access;
        this.mapper = mapper;
        this.tier1Auth = tier1Auth;
        this.catalogue = catalogue;
        this.properties = properties;
        this.json = json;
        this.tx = tx;
        this.clock = clock;
    }

    /**
     * Upload into a document slot (PATCH .../documents).
     *
     * @param id the request
     * @param body slot id, file name, base64 content
     * @param user the owner
     * @return the request
     */
    public RequestDto upload(UUID id, UploadBody body, CurrentUser user) {
        byte[] content = decode(body.content());
        if (content.length > properties.maxDocumentBytes()) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The document is larger than 10 MiB");
        }
        if (content.length == 0) {
            throw ApiException.invalid("The document must not be empty");
        }
        String filename = body.filename().trim();
        if (filename.isEmpty() || !PlainText.isPlainText(filename) || filename.contains("\n")) {
            throw ApiException.invalid("'filename' must be 1 to 255 characters without control characters");
        }
        return tx.execute(status -> {
            RequestEntity request = access.loadOwned(id, user);
            DocumentEntity document = request.getDocuments().stream()
                    .filter(d -> d.getId().equals(body.id()))
                    .findFirst()
                    .orElseThrow(() -> ApiException.invalid("'id' is not a document of this onboarding request"));
            if (!RequestStateMachine.allows(request.getStatus(), Action.APPLICANT_DOCUMENT_CHANGE)) {
                throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
            }
            if (document.getType() == DocumentType.EIDAS) {
                throw ApiException.invalid("A document of type eIDAS is filled by fetching the eIDAS attributes");
            }
            if (!ContentSignature.matches(document.getMimeTypeValue(), content)) {
                throw ApiException.invalid("The content does not match the mime type " + document.getMimeTypeValue());
            }
            store(request, document, filename, content);
            requests.flush();
            return mapper.toDto(request);
        });
    }

    private static byte[] decode(String base64) {
        try {
            return Base64.getMimeDecoder().decode(base64.strip());
        } catch (IllegalArgumentException e) {
            throw ApiException.invalid("'content' must be base64");
        }
    }

    private void store(RequestEntity request, DocumentEntity document, String filename, byte[] content) {
        Instant now = clock.instant();
        DocumentContentEntity stored = contents.findById(document.getId()).orElse(null);
        if (stored == null) {
            contents.save(new DocumentContentEntity(document.getId(), content));
        } else {
            stored.setContent(content);
        }
        document.contentSet(filename, content.length, now);
        resetExecutions(request, document);
        request.touch(now);
    }

    private static void resetExecutions(RequestEntity request, DocumentEntity document) {
        for (RuleExecutionEntity execution : request.getExecutions()) {
            if (document.getId().equals(execution.getDocumentId())) {
                execution.reset();
            }
        }
    }

    /**
     * Removes the content of a document (DELETE .../documents/{documentId}); the slot stays.
     *
     * @param id the request
     * @param documentId the document
     * @param user the owner
     */
    public void deleteContent(UUID id, UUID documentId, CurrentUser user) {
        tx.executeWithoutResult(status -> {
            RequestEntity request = access.loadOwned(id, user);
            DocumentEntity document = find(request, documentId);
            if (!RequestStateMachine.allows(request.getStatus(), Action.APPLICANT_DOCUMENT_CHANGE)) {
                throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
            }
            Instant now = clock.instant();
            contents.findById(document.getId()).ifPresent(contents::delete);
            document.contentRemoved(now);
            resetExecutions(request, document);
            request.touch(now);
        });
    }

    /**
     * The NOTARY asks for one more document (POST .../documents).
     *
     * @param id the request
     * @param body description and mime type
     * @return the request
     */
    public RequestDto requestAdditional(UUID id, AdditionalDocumentBody body) {
        String description = body.description().trim();
        if (description.isEmpty() || !PlainText.isPlainText(description)) {
            throw ApiException.invalid("'description' must be 1 to 255 characters of plain text");
        }
        return tx.execute(status -> {
            MimeTypeEntity mime = mimeTypes
                    .findById(body.mimeType().id())
                    .orElseThrow(() -> ApiException.invalid("'mimeType.id' is not a known mime type"));
            RequestEntity request = access.loadAny(id);
            if (!RequestStateMachine.allows(request.getStatus(), Action.NOTARY_REQUEST_DOCUMENT)) {
                throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
            }
            Instant now = clock.instant();
            int position = request.getDocuments().stream()
                            .mapToInt(DocumentEntity::getPosition)
                            .max()
                            .orElse(-1)
                    + 1;
            DocumentEntity document = new DocumentEntity(UUID.randomUUID(), request, position, now);
            document.describe(null, description, description, true, DocumentType.UPLOAD);
            document.mimeType(mime.getId(), mime.getValue(), mime.getDescription());
            request.getDocuments().add(document);
            request.touch(now);
            requests.flush();
            return mapper.toDto(request);
        });
    }

    /**
     * One document with its content (GET .../documents/{documentId}).
     *
     * @param id the request
     * @param documentId the document
     * @param user the caller
     * @return the document
     */
    public DocumentDto get(UUID id, UUID documentId, CurrentUser user) {
        return tx.execute(status -> {
            RequestEntity request = access.load(id, user);
            DocumentEntity document = find(request, documentId);
            byte[] content = document.hasContent()
                    ? contents.findById(document.getId())
                            .map(DocumentContentEntity::getContent)
                            .orElse(null)
                    : null;
            List<RuleExecutionEntity> executions = request.getExecutions().stream()
                    .filter(e -> document.getId().equals(e.getDocumentId()))
                    .toList();
            return mapper.document(document, executions, content);
        });
    }

    private static DocumentEntity find(RequestEntity request, UUID documentId) {
        return request.getDocuments().stream()
                .filter(d -> d.getId().equals(documentId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("The document does not exist"));
    }

    /**
     * The attributes of a fetched eIDAS document (GET .../documents/{documentId}/eidasAttributes).
     *
     * @param id the request
     * @param documentId the document
     * @param user the caller
     * @return the attributes with their values
     */
    public List<EidasAttributeWithValueDto> eidasAttributes(UUID id, UUID documentId, CurrentUser user) {
        return tx.execute(status -> {
            RequestEntity request = access.load(id, user);
            DocumentEntity document = find(request, documentId);
            if (document.getType() != DocumentType.EIDAS) {
                throw ApiException.invalid(Messages.EIDAS_ONLY_ON_EIDAS_DOCUMENTS);
            }
            byte[] content = document.hasContent()
                    ? contents.findById(document.getId())
                            .map(DocumentContentEntity::getContent)
                            .orElse(null)
                    : null;
            if (content == null) {
                throw ApiException.invalid(Messages.EIDAS_NOT_UPLOADED);
            }
            return EidasDocument.parse(content, json, catalogue)
                    .map(EidasDocument::asDtos)
                    .orElseThrow(
                            () -> new ApiException(ProblemType.INTERNAL_ERROR, "The stored eIDAS document is invalid"));
        });
    }

    /**
     * Fetches the eIDAS document of the caller from the Tier 1 authentication provider into an EIDAS slot (POST
     * .../documents/{documentId}/eidasAttributes).
     *
     * @param id the request
     * @param documentId the EIDAS slot
     * @param user the owner, logged in with eIDAS
     */
    public void fetchEidas(UUID id, UUID documentId, CurrentUser user) {
        tx.executeWithoutResult(status -> checkFetch(id, documentId, user));
        byte[] raw = tier1Auth.fetchEidasDocument(user.sub());
        if (EidasDocument.parse(raw, json, catalogue).isEmpty()) {
            throw new ApiException(
                    ProblemType.DEPENDENCY_UNAVAILABLE,
                    "The Tier 1 authentication provider answered an invalid document");
        }
        tx.executeWithoutResult(status -> {
            RequestEntity request = checkFetch(id, documentId, user);
            DocumentEntity document = find(request, documentId);
            store(request, document, "eidas-attributes.json", raw);
        });
    }

    private RequestEntity checkFetch(UUID id, UUID documentId, CurrentUser user) {
        RequestEntity request = access.loadOwned(id, user);
        DocumentEntity document = find(request, documentId);
        if (!RequestStateMachine.allows(request.getStatus(), Action.APPLICANT_DOCUMENT_CHANGE)) {
            throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
        }
        if (user.authProvider() != AuthProvider.EIDAS) {
            throw new ApiException(ProblemType.AUTHENTICATION_METHOD_NOT_ALLOWED, Messages.ONLY_EIDAS_USERS);
        }
        if (document.getType() != DocumentType.EIDAS) {
            throw ApiException.precondition(Messages.ONLY_EIDAS_DOCUMENT);
        }
        return request;
    }
}
