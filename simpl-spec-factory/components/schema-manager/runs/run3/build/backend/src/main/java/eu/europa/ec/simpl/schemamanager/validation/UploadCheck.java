package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import org.apache.tika.detect.Detector;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.mime.MediaType;
import org.apache.tika.mime.MimeTypes;
import org.springframework.stereotype.Component;

/**
 * Check (1) of D22: the upload is a .ttl file of a text type. File type detection uses Apache Tika
 * (technology stack), never the content type the client declares.
 */
@Component
public class UploadCheck {

    static final String INVALID_EXTENSION = "Invalid file extension.";
    static final String MEDIA_TYPE_ERROR = "Media type check error: ";

    private final Detector detector = MimeTypes.getDefaultMimeTypes();

    /**
     * Checks the file name and the detected media type.
     *
     * @param upload the uploaded file
     * @throws ProblemException 400 when the file is not a .ttl file of a text type
     */
    public void check(SchemaUpload upload) {
        String fileName = upload.fileName();
        if (fileName == null || !fileName.toLowerCase(Locale.ROOT).endsWith(".ttl")) {
            throw ProblemException.badRequest(INVALID_EXTENSION);
        }
        MediaType detected = detect(upload);
        boolean text = "text".equals(detected.getType()) || MediaType.OCTET_STREAM.equals(detected) && isEmpty(upload);
        if (!text) {
            throw ProblemException.badRequest(
                    MEDIA_TYPE_ERROR + "the file content is of type " + detected + ", a text type is expected.");
        }
    }

    private static boolean isEmpty(SchemaUpload upload) {
        return upload.content().length == 0;
    }

    private MediaType detect(SchemaUpload upload) {
        Metadata metadata = new Metadata();
        metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, upload.fileName());
        try (InputStream input = new ByteArrayInputStream(upload.content())) {
            return detector.detect(input, metadata);
        } catch (IOException e) {
            throw ProblemException.badRequest(MEDIA_TYPE_ERROR + "the file type could not be detected.");
        }
    }
}
