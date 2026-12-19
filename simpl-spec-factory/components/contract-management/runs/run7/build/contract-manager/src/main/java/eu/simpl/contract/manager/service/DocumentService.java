package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.text.Hashes;
import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.Messages;
import eu.simpl.contract.common.web.ProblemType;
import eu.simpl.contract.manager.store.DocumentStore;
import eu.simpl.contract.manager.store.DocumentStore.Document;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

/** Contract Clause document upload (D25): object storage first, then the metadata; on failure the object goes. */
@Service
public class DocumentService {
    public static final long MAX_BYTES = 10L * 1024 * 1024;
    static final String PDF = "application/pdf";
    static final String TEXT = "text/plain";
    static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    static final Set<String> ALLOWED = Set.of(PDF, TEXT, DOCX);
    private static final Logger LOG = LoggerFactory.getLogger(DocumentService.class);
    private static final Tika TIKA = new Tika();
    private final ObjectStorage storage;
    private final DocumentStore documents;

    public DocumentService(ObjectStorage storage, DocumentStore documents) {
        this.storage = storage;
        this.documents = documents;
    }

    public Map<String, Object> upload(String fileName, String declaredType, byte[] content, String basePath) {
        checkFile(fileName, content);
        String declared = checkedType(declaredType, content);
        String id = UUID.randomUUID().toString();
        String hash = Hashes.sha256(content);
        storage.put(id, content, declared);
        try {
            documents.insert(new Document(id, fileName, declared, hash, content.length, id, Times.now()));
        } catch (RuntimeException e) {
            try {
                storage.delete(id);
            } catch (RuntimeException d) {
                LOG.atError()
                        .addKeyValue("documentId", id)
                        .log("could not remove the object after a failed metadata write");
            }
            throw e;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("documentId", id);
        m.put("documentName", fileName);
        m.put("mediaType", declared);
        m.put("hash", hash);
        m.put("hashAlgorithm", "SHA-256");
        m.put("documentReference", basePath + "/contractClauseDocuments/" + id);
        return m;
    }

    /** Size, emptiness and name of the file, in that order. */
    private static void checkFile(String fileName, byte[] content) {
        if (content.length > MAX_BYTES) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, Messages.TOO_LARGE);
        }
        if (content.length == 0) {
            throw ApiException.badRequest("file", "The file is empty.");
        }
        if (fileName == null
                || fileName.isBlank()
                || fileName.length() > 256
                || !eu.simpl.contract.common.json.TextRules.isPlainText(fileName)) {
            throw ApiException.badRequest("file", "The file needs a name of 1 to 256 characters.");
        }
    }

    /** The declared base type, when it is allowed and matches the detected content type. */
    private static String checkedType(String declaredType, byte[] content) {
        String declared = baseType(declaredType);
        String detected = detect(content);
        if (declared == null || !ALLOWED.contains(declared) || !declared.equals(detected)) {
            throw new ApiException(
                    ProblemType.UNSUPPORTED_MEDIA_TYPE,
                    "The file type is not supported or does not match its content.");
        }
        return declared;
    }

    static String baseType(String type) {
        if (type == null) {
            return null;
        }
        try {
            MediaType m = MediaType.parseMediaType(type);
            return m.getType() + "/" + m.getSubtype();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Type detection from the content (Apache Tika), with the OOXML package checked for a Word document. */
    static String detect(byte[] content) {
        String t = TIKA.detect(content);
        if (PDF.equals(t) || TEXT.equals(t)) {
            return t;
        }
        if (DOCX.equals(t) || "application/zip".equals(t) || "application/x-tika-ooxml".equals(t)) {
            return isWordPackage(content) ? DOCX : t;
        }
        return t;
    }

    static boolean isWordPackage(byte[] content) {
        boolean types = false;
        boolean document = false;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(content))) {
            ZipEntry e;
            int n = 0;
            while ((e = zip.getNextEntry()) != null && n++ < 1000) {
                types |= "[Content_Types].xml".equals(e.getName());
                document |= "word/document.xml".equals(e.getName());
            }
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
        return types && document;
    }
}
