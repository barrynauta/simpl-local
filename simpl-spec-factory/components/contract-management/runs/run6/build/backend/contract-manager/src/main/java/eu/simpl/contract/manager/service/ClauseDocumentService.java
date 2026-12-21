package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.ErrorCode;
import eu.simpl.contract.common.TextRules;
import eu.simpl.contract.manager.persistence.ClauseDocumentRepository;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Contract Clause document upload (D25): type from the content, new documentId every time, SHA-256 metadata. */
@Service
public class ClauseDocumentService {

    public static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    static final Set<String> ACCEPTED = Set.of("application/pdf", "text/plain", DOCX);

    private final DocumentStore store;
    private final ClauseDocumentRepository repository;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final Tika tika = new Tika();

    public ClauseDocumentService(
            DocumentStore store, ClauseDocumentRepository repository, TransactionTemplate tx, Clock clock) {
        this.store = store;
        this.repository = repository;
        this.tx = tx;
        this.clock = clock;
    }

    /** The media type detected from the content, checked against the declared part type (415 otherwise). */
    public String mediaType(byte[] content, String fileName, String declared) {
        String detected = normalise(tika.detect(content, fileName));
        if ("application/x-tika-ooxml".equals(detected) && fileName != null && fileName.endsWith(".docx")) {
            detected = DOCX;
        }
        String claimed = declared == null ? null : normalise(declared);
        if (!ACCEPTED.contains(detected) || !detected.equals(claimed)) {
            throw new ApiException(
                    ErrorCode.UNSUPPORTED_MEDIA_TYPE,
                    "The document type is not supported or does not match its content");
        }
        return detected;
    }

    public Map<String, Object> store(String fileName, String mediaType, byte[] content) {
        UUID id = UUID.randomUUID();
        String hash = TextRules.sha256Hex(content);
        try {
            store.put(id.toString(), content, mediaType);
        } catch (RuntimeException e) {
            throw ApiException.serverError("The document could not be stored", e);
        }
        try {
            tx.executeWithoutResult(s -> repository.insert(
                    id,
                    fileName,
                    mediaType,
                    hash,
                    content.length,
                    clock.instant().truncatedTo(ChronoUnit.MICROS)));
        } catch (RuntimeException e) {
            store.delete(id.toString());
            throw ApiException.serverError("The document metadata could not be stored", e);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("documentId", id.toString());
        body.put("documentName", fileName);
        body.put("mediaType", mediaType);
        body.put("hash", hash);
        body.put("hashAlgorithm", "SHA-256");
        body.put("documentReference", "/contract/v1/contractClauseDocuments/" + id);
        return body;
    }

    static String normalise(String type) {
        int semicolon = type.indexOf(';');
        return (semicolon < 0 ? type : type.substring(0, semicolon)).trim().toLowerCase(java.util.Locale.ROOT);
    }
}
