package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.text.PlainText;
import eu.simpl.contract.common.text.Sha256;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.ProblemType;
import eu.simpl.contract.manager.store.DocumentStore;
import eu.simpl.contract.manager.store.DocumentStore.DocumentMetadata;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Contract Clause document upload (D25, D33): type check, object first, then metadata; never overwrites. */
@Service
public class DocumentService {

    public static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Logger LOG = LoggerFactory.getLogger(DocumentService.class);

    private final ObjectStorage storage;
    private final DocumentStore documents;
    private final TransactionTemplate tx;
    private final Clock clock;

    public DocumentService(ObjectStorage storage, DocumentStore documents, TransactionTemplate tx, Clock clock) {
        this.storage = storage;
        this.documents = documents;
        this.tx = tx;
        this.clock = clock;
    }

    public DocumentMetadata upload(String fileName, String declaredType, byte[] content) {
        if (content.length > MAX_BYTES) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The document is larger than 10 MiB");
        }
        if (content.length == 0) {
            throw ApiException.badRequest("file", "must not be empty");
        }
        String name = documentName(fileName);
        String mediaType = checkType(declaredType, content);
        UUID id = UUID.randomUUID();
        DocumentMetadata metadata =
                new DocumentMetadata(id, name, mediaType, Sha256.hex(content), content.length, clock.instant());
        try {
            storage.put(id.toString(), content, mediaType);
        } catch (RuntimeException e) {
            LOG.atError().setCause(e).log("document could not be stored");
            throw ApiException.serverError(Details.DOCUMENT_STORAGE);
        }
        try {
            tx.executeWithoutResult(status -> documents.insert(metadata));
        } catch (RuntimeException e) {
            storage.delete(id.toString());
            throw e;
        }
        return metadata;
    }

    static String documentName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw ApiException.badRequest("file", "needs a file name");
        }
        String name = fileName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        if (name.isBlank() || name.length() > 255 || PlainText.hasForbiddenControl(name) || name.contains("\n")) {
            throw ApiException.badRequest("file", "has an invalid file name");
        }
        return name;
    }

    static String checkType(String declaredType, byte[] content) {
        String declared = baseType(declaredType);
        Optional<String> detected = DocumentTypes.detect(content);
        if (declared == null
                || !DocumentTypes.ACCEPTED.contains(declared)
                || detected.isEmpty()
                || !detected.get().equals(declared)) {
            throw new ApiException(
                    ProblemType.UNSUPPORTED_MEDIA_TYPE,
                    "Only PDF, plain text and Word documents whose content matches the declared type are accepted");
        }
        return declared;
    }

    private static String baseType(String value) {
        if (value == null) {
            return null;
        }
        try {
            MediaType type = MediaType.parseMediaType(value);
            return (type.getType() + "/" + type.getSubtype()).toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
