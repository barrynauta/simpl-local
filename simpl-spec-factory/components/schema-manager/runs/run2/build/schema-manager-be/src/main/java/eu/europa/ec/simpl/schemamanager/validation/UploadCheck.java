package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import java.util.Locale;
import org.apache.tika.Tika;
import org.springframework.stereotype.Component;

/**
 * Stage 1 of schema validation (D22): the upload is a .ttl file of a text type. The media type is
 * detected with Apache Tika from the content and the file name, never taken from the client.
 */
@Component
public class UploadCheck {

    /** Detail of a file name without the .ttl extension. */
    public static final String INVALID_EXTENSION = "Invalid file extension.";

    private final Tika tika;

    /** @param tika the Tika facade */
    public UploadCheck(Tika tika) {
        this.tika = tika;
    }

    /**
     * @param fileName original file name, may be null
     * @param content file content
     * @throws InvalidRequestException when the file is not a .ttl text file
     */
    public void check(String fileName, byte[] content) {
        if (fileName == null || !fileName.toLowerCase(Locale.ROOT).endsWith(".ttl")) {
            throw new InvalidRequestException(INVALID_EXTENSION);
        }
        String detected = tika.detect(content, fileName);
        if (detected == null || !detected.startsWith("text/")) {
            throw new InvalidRequestException(
                    "Media type check error: the file content is of type '" + detected + "', a text type is required.");
        }
    }
}
