package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.ContentRules;
import eu.simpl.contract.common.Hashes;
import eu.simpl.contract.common.ProblemType;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.store.ContractClauseDocument;
import eu.simpl.contract.manager.store.DocumentRepository;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketVersioningArgs;
import io.minio.messages.VersioningConfiguration;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Contract Clause document upload (D25, D33): type detected from the content with Apache Tika, bytes in object
 * storage (MinIO), metadata in the database; a new documentId every time, nothing overwritten.
 */
@Service
public class DocumentService {

    public static final long MAX_BYTES = 10L * 1024 * 1024;
    public static final String PDF = "application/pdf";
    public static final String TEXT = "text/plain";
    public static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    public static final String STORAGE_UNAVAILABLE = "Document storage unavailable";
    private static final Set<String> ACCEPTED = Set.of(PDF, TEXT, DOCX);
    private static final Logger LOG = LoggerFactory.getLogger(DocumentService.class);

    private final MinioClient minio;
    private final DocumentRepository documents;
    private final ManagerProperties properties;
    private final Clock clock;
    private final Tika tika = new Tika();

    public DocumentService(MinioClient minio, DocumentRepository documents, ManagerProperties properties, Clock clock) {
        this.minio = minio;
        this.documents = documents;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Stores an uploaded document and returns its metadata.
     *
     * @param file the part 'file'
     * @return the metadata
     */
    public ContractClauseDocument upload(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (file.isEmpty()) {
            throw ApiException.badRequest("file", "The file is empty");
        }
        if (name == null || name.isBlank() || name.length() > 256 || !ContentRules.isPlainText(name)) {
            throw ApiException.badRequest("file", "The file name must be 1 to 256 characters of plain text");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The file is larger than 10 MiB");
        }
        byte[] bytes = read(file);
        String declared = baseType(file.getContentType());
        String detected = detect(bytes, name, declared);
        if (!ACCEPTED.contains(declared) || !declared.equals(detected)) {
            throw new ApiException(
                    ProblemType.UNSUPPORTED_MEDIA_TYPE,
                    "Only PDF, plain text and DOCX are accepted, and the content must match the declared type");
        }
        UUID id = UUID.randomUUID();
        ContractClauseDocument document = new ContractClauseDocument(
                id, name, detected, Hashes.sha256Hex(bytes), bytes.length, id.toString(), clock.instant());
        putObject(document, bytes);
        try {
            documents.insert(document);
        } catch (RuntimeException e) {
            removeObject(document);
            throw e;
        }
        LOG.atInfo().addKeyValue("documentId", id).log("Contract Clause document stored");
        return document;
    }

    String detect(byte[] bytes, String name, String declared) {
        String detected = baseType(tika.detect(bytes, name));
        boolean zipFamily = detected.equals("application/x-tika-ooxml") || detected.equals("application/zip");
        if (DOCX.equals(declared) && zipFamily && hasWordDocument(bytes)) {
            return DOCX;
        }
        return detected;
    }

    static boolean hasWordDocument(byte[] bytes) {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if ("word/document.xml".equals(entry.getName())) {
                    return true;
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
        return false;
    }

    static String baseType(String type) {
        if (type == null) {
            return "";
        }
        try {
            MediaType media = MediaType.parseMediaType(type);
            return (media.getType() + "/" + media.getSubtype()).toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException e) {
            return "";
        }
    }

    private static byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("file", "The file cannot be read");
        }
    }

    private void putObject(ContractClauseDocument document, byte[] bytes) {
        try {
            minio.putObject(
                    PutObjectArgs.builder().bucket(properties.documents().bucket()).object(document.objectKey()).stream(
                                    new ByteArrayInputStream(bytes), bytes.length, -1)
                            .contentType(document.mediaType())
                            .build());
        } catch (Exception e) {
            LOG.atError().setCause(e).log("Object storage did not take the document");
            throw ApiException.internal(STORAGE_UNAVAILABLE);
        }
    }

    private void removeObject(ContractClauseDocument document) {
        try {
            minio.removeObject(RemoveObjectArgs.builder()
                    .bucket(properties.documents().bucket())
                    .object(document.objectKey())
                    .build());
        } catch (Exception e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("documentId", document.documentId())
                    .log("Stored object could not be removed after a metadata failure");
        }
    }

    /** Creates the bucket with versioning when missing (Q4); a failure is logged and retried at the next start. */
    @EventListener(ApplicationReadyEvent.class)
    public void prepareBucket() {
        String bucket = properties.documents().bucket();
        try {
            if (!minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            minio.setBucketVersioning(SetBucketVersioningArgs.builder()
                    .bucket(bucket)
                    .config(new VersioningConfiguration(VersioningConfiguration.Status.ENABLED, null))
                    .build());
        } catch (Exception e) {
            LOG.atWarn().setCause(e).log("Object storage bucket not prepared");
        }
    }
}
