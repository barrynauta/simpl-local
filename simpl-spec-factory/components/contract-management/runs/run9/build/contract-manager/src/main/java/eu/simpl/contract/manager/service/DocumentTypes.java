package eu.simpl.contract.manager.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipFile;
import org.apache.tika.Tika;

/**
 * Detects the type of an uploaded document from its content (D25) with Apache Tika; a Word document is
 * told apart from another ZIP by its central directory, read with the JDK without inflating anything.
 */
public final class DocumentTypes {

    public static final String PDF = "application/pdf";
    public static final String TEXT = "text/plain";
    public static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    public static final Set<String> ACCEPTED = Set.of(PDF, TEXT, DOCX);

    private static final Tika TIKA = new Tika();

    private DocumentTypes() {}

    public static Optional<String> detect(byte[] content) {
        String detected;
        try (InputStream in = new ByteArrayInputStream(content)) {
            detected = TIKA.detect(in);
        } catch (IOException e) {
            return Optional.empty();
        }
        if (PDF.equals(detected) || TEXT.equals(detected)) {
            return Optional.of(detected);
        }
        if (("application/zip".equals(detected)
                        || detected.startsWith("application/x-tika-ooxml")
                        || DOCX.equals(detected))
                && isWordDocument(content)) {
            return Optional.of(DOCX);
        }
        return Optional.empty();
    }

    static boolean isWordDocument(byte[] content) {
        Path file = null;
        try {
            file = Files.createTempFile("upload", ".zip");
            Files.write(file, content);
            try (ZipFile zip = new ZipFile(file.toFile())) {
                return zip.getEntry("word/document.xml") != null && zip.getEntry("[Content_Types].xml") != null;
            }
        } catch (IOException e) {
            return false;
        } finally {
            if (file != null) {
                try {
                    Files.deleteIfExists(file);
                } catch (IOException ignored) {
                    // the temporary file is removed by the operating system later
                }
            }
        }
    }
}
